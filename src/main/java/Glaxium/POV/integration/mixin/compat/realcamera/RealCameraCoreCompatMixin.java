package Glaxium.POV.integration.mixin.compat.realcamera;

import Glaxium.POV.utils.PovEffectSuppression;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.xtracr.realcamera.RealCameraCore"},
   remap = false
)
public abstract class RealCameraCoreCompatMixin {
   @Inject(
      method = {"isActive"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void bbsPov$preventRealCameraActiveInBbs(CallbackInfoReturnable<Boolean> info) {
      if (PovEffectSuppression.isBbsActive()) {
         info.setReturnValue(false);
      }
   }
}
