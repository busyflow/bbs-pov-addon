package Glaxium.POV.integration.mixin.compat.realcamera;

import Glaxium.POV.utils.PovEffectSuppression;
import net.minecraft.client.render.Frustum;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.xtracr.realcamera.mixins.MixinEntityRenderer"},
   remap = false
)
public abstract class RealCameraEntityRendererCompatMixin {
   @Inject(
      method = {"realCamera$onShouldRenderHEAD"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private <T extends Entity> void bbsPov$preventForcedPlayerRenderInBbs(
      T entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> info
   ) {
      if (PovEffectSuppression.isBbsActive()) {
         info.cancel();
      }
   }
}
