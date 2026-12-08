package yagen.waitmydawn.pack_up.client;

import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.menu.LootSort;
import yagen.waitmydawn.pack_up.network.ClientAction;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.List;

final class JeiBookmarks {
    private static final Access ACCESS = discover();

    private JeiBookmarks() {}

    static boolean available() {
        if (ACCESS == null) return false;
        try {
            return ACCESS.overlay() != null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    static List<String> itemIds() {
        if (ACCESS == null) return List.of();
        try {
            Object overlay = ACCESS.overlay();
            if (overlay == null) return List.of();
            Object list = ACCESS.listGetter() == null ? ACCESS.listField().get(overlay) : ACCESS.listGetter().invoke(overlay);
            var ids = new LinkedHashSet<String>();
            int budget = ClientAction.FAVORITE_ID_BUDGET;
            for (Object element : (Iterable<?>) ACCESS.elements().invoke(list)) {
                Object typed = ACCESS.typedIngredient().invoke(element);
                if (typed == null || !(ACCESS.ingredient().invoke(typed) instanceof ItemStack stack) || stack.isEmpty()) continue;
                String id = LootSort.itemId(stack);
                // Registry identifiers are ASCII. Reserve two bytes for each encoded length.
                if (id.length() > ClientAction.MAX_FAVORITE_ID || id.length() + 2 > budget) continue;
                if (ids.add(id)) budget -= id.length() + 2;
                if (ids.size() == ClientAction.MAX_FAVORITES) break;
            }
            return List.copyOf(ids);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return List.of();
        }
    }

    private static Access discover() {
        try {
            ClassLoader loader = JeiBookmarks.class.getClassLoader();
            Class<?> overlay = Class.forName("mezz.jei.gui.overlay.bookmarks.BookmarkOverlay", false, loader);
            Method listGetter = null;
            Field listField = null;
            try {
                listGetter = overlay.getMethod("getBookmarkList");
            } catch (NoSuchMethodException olderJei) {
                listField = overlay.getDeclaredField("bookmarkList");
                if (!listField.trySetAccessible()) return null;
            }
            Class<?> list = listGetter == null ? listField.getType() : listGetter.getReturnType();
            Method runtime = Class.forName("mezz.jei.common.Internal", false, loader).getMethod("getJeiRuntime");
            Method overlayGetter = runtime.getReturnType().getMethod("getBookmarkOverlay");
            Method typed = Class.forName("mezz.jei.gui.overlay.elements.IElement", false, loader).getMethod("getTypedIngredient");
            return new Access(overlay, runtime, overlayGetter, listGetter, listField, list.getMethod("getElements"), typed,
                    typed.getReturnType().getMethod("getIngredient"));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private record Access(Class<?> overlayType, Method runtime, Method overlayGetter, Method listGetter, Field listField,
                          Method elements, Method typedIngredient, Method ingredient) {
        Object overlay() throws ReflectiveOperationException {
            Object current = runtime.invoke(null);
            Object overlay = current == null ? null : overlayGetter.invoke(current);
            return overlayType.isInstance(overlay) ? overlay : null;
        }
    }
}
