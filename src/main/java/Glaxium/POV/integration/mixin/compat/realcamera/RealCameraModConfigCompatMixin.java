package Glaxium.POV.integration.mixin.compat.realcamera;

import Glaxium.POV.utils.PovEffectSuppression;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"com.xtracr.realcamera.config.ModConfig"},
   remap = false
)
public abstract class RealCameraModConfigCompatMixin {
   @Inject(
      method = {"shouldDisableMod"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$disableRealCameraInBbsFilm(MinecraftClient client, CallbackInfoReturnable<Boolean> info) {
      if (PovEffectSuppression.isBbsActive()) {
         info.setReturnValue(true);
      }
   }

   @Inject(
      method = {"shouldDisableRendering"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$disableRealCameraRenderingInBbsFilm(MinecraftClient client, CallbackInfoReturnable<Boolean> info) {
      if (PovEffectSuppression.isBbsActive()) {
         info.setReturnValue(true);
      }
   }
}
