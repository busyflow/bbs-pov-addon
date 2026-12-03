package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.playback.PovReplayParticleEmitter;
import Glaxium.POV.playback.sound.PovReplaySoundManager;
import net.minecraft.client.particle.ParticleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ParticleManager.class})
public abstract class ParticleManagerPlaybackPovMixin {
   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void bbsPov$tickReplayParticles(CallbackInfo ci) {
      PovReplayParticleEmitter.tick();
      PovReplaySoundManager.tick();
   }
}
