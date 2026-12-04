package Glaxium.POV.integration.mixin.compat.realcamera;

import Glaxium.POV.utils.PovEffectSuppression;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.xtracr.realcamera.mixins.MixinCamera"},
   remap = false
)
public abstract class RealCameraCameraCompatMixin {
   @Inject(
      method = {"realCamera$updateCamera"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$preventRealCameraUpdateInBbs(
      BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo info
   ) {
      if (PovEffectSuppression.isBbsActive()) {
         info.cancel();
      }
   }
}
