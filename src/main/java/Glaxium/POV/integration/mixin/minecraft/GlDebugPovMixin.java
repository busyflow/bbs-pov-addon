package Glaxium.POV.integration.mixin.minecraft;

import net.minecraft.client.gl.GlDebug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GlDebug.class})
public class GlDebugPovMixin {
   @Inject(
      method = {"enableDebug"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void bbsPov$disableGlDebug(int verbosity, boolean sync, CallbackInfo info) {
      info.cancel();
   }

   @Inject(
      method = {"info(IIIIIJJ)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void bbsPov$suppressGlDebug(int source, int type, int id, int severity, int messageLength, long message, long l, CallbackInfo info) {
      info.cancel();
   }
}
