package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.camera.clip.PovCameraClip;
import Glaxium.POV.camera.clip.PovCameraClips;
import Glaxium.POV.replay.PovRealView;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.FirstPersonFilmController;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.entities.IEntity;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {FirstPersonFilmController.class},
   remap = false
)
public class FirstPersonFilmControllerPovMixin {
   @Inject(
      method = {"renderEntity"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$hideHeadLookSourceActor(WorldRenderContext context, Replay replay, IEntity entity, CallbackInfo info) {
      FirstPersonFilmController controller = (FirstPersonFilmController)(Object)this;
      Film film = controller.film;
      if (film != null) {
         float transition = controller.paused ? 0.0F : Math.max(0.0F, Math.min(1.0F, context.tickDelta()));
         float filmTick = (float)controller.getTick() + transition;
         PovCameraClip clip = PovCameraClips.resolve(film, filmTick);
         if (clip != null
            && (Boolean)clip.headLook.get()
            && PovCameraClip.isFirstPerson(replay, (float)replay.getTick(controller.getTick()) + transition)
            && replay == PovCameraClips.resolveReplay(film, clip)) {
            if (PovRealView.isRealViewEnabled(replay)) {
               PovRealView.setHeadSuppressed(true);
            } else {
               info.cancel();
            }
         }
      }
   }

   @Inject(
      method = {"renderEntity"},
      at = {@At("RETURN")}
   )
   private void bbsPov$resetHeadSuppressed(WorldRenderContext context, Replay replay, IEntity entity, CallbackInfo info) {
      PovRealView.setHeadSuppressed(false);
   }
}
