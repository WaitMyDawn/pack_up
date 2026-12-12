package yagen.waitmydawn.pack_up.compat.create;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.storage.LootPackage;
import yagen.waitmydawn.pack_up.storage.StackData;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class CreateBridge {
    private CreateBridge() {}

    private static final ClassValue<FilterAccess> FILTERS = new ClassValue<>() {
        @Override protected FilterAccess computeValue(Class<?> type) {
            return new FilterAccess(method(type, "test", ItemStack.class), method(type, "getFilter"),
                    field(type, "blockEntity"));
        }
    };
    private static final ClassValue<FunnelAccess> FUNNELS = new ClassValue<>() {
        @Override protected FunnelAccess computeValue(Class<?> type) {
            return new FunnelAccess(field(type, "invManipulation"), method(type, "getAmountToExtract"),
                    method(type, "getModeToExtract"), method(type, "flap", boolean.class),
                    method(type, "onTransfer", ItemStack.class));
        }
    };
    private static final ClassValue<Insertion> INSERTION = new ClassValue<>() {
        @Override protected Insertion computeValue(Class<?> type) {
            return new Insertion(method(type, "simulate"), method(type, "insert", ItemStack.class));
        }
    };
    private static final ClassValue<Field> BELTS = new ClassValue<>() {
        @Override protected Field computeValue(Class<?> type) {
            return field(type, "belt");
        }
    };
    private static final ClassValue<Method> NOTIFY = new ClassValue<>() {
        @Override protected Method computeValue(Class<?> type) {
            return method(type, "notifyUpdate");
        }
    };
    private static final ClassValue<Field> TRANSPORT = new ClassValue<>() {
        @Override protected Field computeValue(Class<?> type) {
            return field(type, "stack");
        }
    };
    private static final ClassValue<ChuteAccess> CHUTES = new ClassValue<>() {
        @Override protected ChuteAccess computeValue(Class<?> type) {
            return new ChuteAccess(method(type, "canAcceptItem", ItemStack.class), method(type, "getExtractionAmount"),
                    method(type, "getExtractionMode"), method(type, "setItem", ItemStack.class, float.class),
                    field(type, "beltBelowOffset"), field(type, "filtering"), ChuteOutput.resolve(type));
        }
    };

    public static boolean filterOnBelt(Object filtering, ItemStack stack, Object beltInventory) {
        FilterAccess filter = FILTERS.get(filtering.getClass());
        boolean matchesPackage = (boolean) call(filter.test, filtering, stack);
        if (!stack.is(Platform.packageItem()) || stack.getCount() != 1) return matchesPackage;
        ItemStack rule = (ItemStack) call(filter.rule, filtering);
        if (rule.isEmpty() || rule.is(Platform.packageItem())) return matchesPackage;

        BlockEntity funnel = (BlockEntity) read(filter.owner, filtering);
        if (!(funnel.getLevel() instanceof ServerLevel level)) return false;
        FunnelAccess access = FUNNELS.get(funnel.getClass());
        Object inventory = read(access.inventory, funnel);
        if (inventory == null) return false;
        Insertion insert = INSERTION.get(inventory.getClass());
        BlockEntity belt = (BlockEntity) read(BELTS.get(beltInventory.getClass()), beltInventory);
        Method notify = NOTIFY.get(belt.getClass());
        int batch = batchSize(call(access.mode, funnel), (int) call(access.amount, funnel));
        List<ItemStack> taken = unload(stack, level, candidate -> (boolean) call(filter.test, filtering, candidate),
                batch, (candidate, simulate) -> {
                    int count = candidate.getCount();
                    if (simulate) call(insert.simulate, inventory);
                    return count - ((ItemStack) call(insert.insert, inventory, candidate)).getCount();
                });
        if (!taken.isEmpty()) {
            call(notify, belt);
            call(access.flap, funnel, true);
            taken.forEach(moved -> call(access.onTransfer, funnel, moved));
        }
        return false;
    }

    public static ItemStack packageOnBelt(Object transported) {
        return (ItemStack) read(TRANSPORT.get(transported.getClass()), transported);
    }

    public static boolean extractFromChute(BlockEntity chute, ItemStack stack, Float location) {
        if (!stack.is(Platform.packageItem()) || stack.getCount() != 1
                || !(chute.getLevel() instanceof ServerLevel level)) return false;
        ChuteAccess access = CHUTES.get(chute.getClass());
        if (access.filter == null) return false;
        Object filter = read(access.filter, chute);
        FilterAccess filtering = FILTERS.get(filter.getClass());
        ItemStack rule = (ItemStack) call(filtering.rule, filter);
        if (rule.isEmpty() || rule.is(Platform.packageItem())) return false;
        int batch = batchSize(call(access.mode, chute), (int) call(access.amount, chute));
        Receiver destination = access.output.receiver(chute);
        if (destination == null) {
            float position = location != null ? location : -(float) read(access.beltOffset, chute);
            destination = new ChuteBuffer(chute, access.set, position);
        }
        return !unload(stack, level, candidate -> (boolean) call(access.accept, chute, candidate), batch, destination).isEmpty();
    }

    private static List<ItemStack> unload(ItemStack stack, ServerLevel level, Predicate<ItemStack> matches,
                                         int batch, Receiver receiver) {
        var pages = LootPackage.editableContents(stack, level.registryAccess());
        List<ItemStack> taken = new ArrayList<>();
        try {
            LootPackage.transferMatching(pages, matches, candidate -> insertBatch(receiver, candidate, batch), taken::add);
        } finally {
            if (!taken.isEmpty()) {
                receiver.finish();
                StackData.writeBag(stack, StackData.writeStorage(pages, level.registryAccess()));
            }
        }
        return taken;
    }

    private static int insertBatch(Receiver receiver, ItemStack candidate, int batch) {
        if (batch > 1) {
            int count = candidate.getCount();
            int requested = count - count % batch;
            if (requested == 0) return 0;
            int room = Math.min(requested, receiver.insert(candidate.copyWithCount(requested), true));
            int accepted = room - room % batch;
            if (accepted <= 0) return 0;
            candidate.setCount(accepted);
        }
        return receiver.insert(candidate, false);
    }

    private static int batchSize(Object mode, int amount) {
        return amount > 0 && mode instanceof Enum<?> option && option.name().equals("EXACTLY") ? amount : 1;
    }

    public static Object replaceOnBelt(Object chute, Object transported, String resultName) {
        Class<?> result = load(chute.getClass(), resultName);
        return call(method(result, "convertTo", transported.getClass()), null, transported);
    }

    private static Class<?> load(Class<?> context, String name) {
        try {
            return Class.forName(name, false, context.getClassLoader());
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("Missing compatibility class " + name, exception);
        }
    }

    private static Field field(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Field result = current.getDeclaredField(name);
                result.setAccessible(true);
                return result;
            } catch (NoSuchFieldException ignored) {
                // Behaviour state may be inherited from the base Create class.
            }
        }
        return null;
    }

    private static Method method(Class<?> type, String name, Class<?>... parameterTypes) {
        try {
            Method result = type.getMethod(name, parameterTypes);
            result.setAccessible(true);
            return result;
        } catch (NoSuchMethodException ignored) {
            // Create Fly exposes inventory operations through inherited interface methods.
        }
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Method result = current.getDeclaredMethod(name, parameterTypes);
                result.setAccessible(true);
                return result;
            } catch (NoSuchMethodException ignored) {
                // Private integration hooks may be declared on a base class.
            }
        }
        throw new IllegalStateException("Missing Create method " + type.getName() + "." + name);
    }

    private static Object call(Method method, Object owner, Object... args) {
        try {
            return method.invoke(owner, args);
        } catch (InvocationTargetException failure) {
            throw new IllegalStateException("Create operation failed: " + method.getName(), failure.getCause());
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static Object read(Field field, Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private record FilterAccess(Method test, Method rule, Field owner) {}
    private record FunnelAccess(Field inventory, Method amount, Method mode, Method flap, Method onTransfer) {}
    private record Insertion(Method simulate, Method insert) {}
    private record ChuteAccess(Method accept, Method amount, Method mode, Method set, Field beltOffset,
                               Field filter, ChuteOutput output) {}

    private interface Receiver {
        int insert(ItemStack stack, boolean simulate);

        default void finish() {}
    }

    private static final class ChuteBuffer implements Receiver {
        private final BlockEntity chute;
        private final Method setItem;
        private final float position;
        private ItemStack held = ItemStack.EMPTY;

        private ChuteBuffer(BlockEntity chute, Method setItem, float position) {
            this.chute = chute;
            this.setItem = setItem;
            this.position = position;
        }

        @Override
        public int insert(ItemStack stack, boolean simulate) {
            if (!held.isEmpty() && !StackData.sameVariant(held, stack)) return 0;
            int room = stack.getMaxStackSize() - held.getCount();
            int accepted = Math.min(room, stack.getCount());
            if (!simulate && accepted > 0) held = stack.copyWithCount(held.getCount() + accepted);
            return accepted;
        }

        @Override
        public void finish() {
            call(setItem, chute, held, position);
        }
    }

    private record ChuteOutput(Method open, Method inventory, Method unwrap, Method capacity, Method insert) {
        private static ChuteOutput resolve(Class<?> chuteType) {
            Method inventory = method(chuteType, "grabCapability", Direction.class);
            Class<?> chuteBlock = load(chuteType, inventory.getDeclaringClass().getPackageName() + ".AbstractChuteBlock");
            Method open = method(chuteBlock, "isOpenChute", BlockState.class);
            Class<?> target = inventory.getReturnType();
            if (Container.class.isAssignableFrom(target)) {
                return new ChuteOutput(open, inventory, null,
                        method(Container.class, "countSpace", ItemStack.class, int.class, Direction.class),
                        method(Container.class, "insertExist", ItemStack.class, Direction.class));
            }
            Method unwrap = null;
            if (target.getName().equals("net.minecraftforge.common.util.LazyOptional")) {
                unwrap = method(target, "orElse", Object.class);
                target = load(chuteType, "net.minecraftforge.items.IItemHandler");
            }
            Class<?> helper = load(chuteType, target.getPackageName() + ".ItemHandlerHelper");
            return new ChuteOutput(open, inventory, unwrap, null,
                    method(helper, "insertItemStacked", target, ItemStack.class, boolean.class));
        }

        private Receiver receiver(BlockEntity chute) {
            // Create's upward output uses the top inventory only when the chute is open.
            if (!(boolean) call(open, null, chute.getBlockState())) return null;
            Object capability = call(inventory, chute, Direction.UP);
            Object target = unwrap == null || capability == null ? capability : call(unwrap, capability, (Object) null);
            if (target == null) return null;
            if (capacity != null) {
                return (stack, simulate) -> simulate
                        ? (int) call(capacity, target, stack, stack.getCount(), Direction.UP)
                        : (int) call(insert, target, stack, Direction.UP);
            }
            return (stack, simulate) -> {
                int count = stack.getCount();
                return count - ((ItemStack) call(insert, null, target, stack, simulate)).getCount();
            };
        }
    }
}
