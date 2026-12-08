package yagen.waitmydawn.pack_up.mixin.create.official;


import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.compat.create.CreateBridge;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.logistics.chute.ChuteBlockEntity", remap = false)
abstract class CreateChuteMixin {
    @Inject(method = {"lambda$extractFromBelt$0", "lambda$extractFromBelt$1", "lambda$extractFromBelt$2"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private void packUp$extract(@Coerce Object transported, CallbackInfoReturnable<Object> cir) {
        BlockEntity chute = (BlockEntity) (Object) this;
        var stack = CreateBridge.packageOnBelt(transported);
        if (CreateBridge.extractFromChute(chute, stack, null)) {
            cir.setReturnValue(CreateBridge.replaceOnBelt(this, transported, "com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour$TransportedResult"));
        }
    }
}
