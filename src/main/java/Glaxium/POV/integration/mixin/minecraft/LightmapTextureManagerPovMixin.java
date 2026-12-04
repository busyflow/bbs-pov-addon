package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.actions.screeneffect.render.PovDarknessHelper;
import Glaxium.POV.utils.PovEffectSuppression;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LightmapTextureManager.class})
public abstract class LightmapTextureManagerPovMixin {
   @Inject(
      method = {"getDarknessFactor"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$suppressDarkness(float delta, CallbackInfoReturnable<Float> info) {
      float povDarkness = PovDarknessHelper.resolveDarknessLightFactor(delta);
      if (povDarkness >= 0.0F) {
         info.setReturnValue(povDarkness);
      } else {
         if (PovEffectSuppression.isBbsActive()) {
            info.setReturnValue(0.0F);
         }
      }
   }
}
