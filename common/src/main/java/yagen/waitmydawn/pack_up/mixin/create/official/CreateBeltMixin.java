package yagen.waitmydawn.pack_up.mixin.create.official;


import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;
import yagen.waitmydawn.pack_up.compat.create.CreateBridge;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.belt.transport.BeltFunnelInteractionHandler", remap = false)
abstract class CreateBeltMixin {

    @Redirect(method = "checkForFunnels", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/filtering/FilteringBehaviour;test(Lnet/minecraft/world/item/ItemStack;)Z"),
            require = 0)
    private static boolean packUp$filter0(@Coerce Object filter, ItemStack stack,
            @Coerce Object inventory, @Coerce Object transported, float nextOffset) {
        return CreateBridge.filterOnBelt(filter, stack, inventory);
    }

}
