package Glaxium.POV.actions.screeneffect.render;

import Glaxium.POV.actions.RecordedPovActions;
import Glaxium.POV.actions.clip.ScreenEffectPovActionClip;
import Glaxium.POV.actions.clip.StatusEffectsPovActionClip;
import Glaxium.POV.actions.statuseffect.StatusEffectEntry;
import Glaxium.POV.camera.clip.PovCameraClip;
import Glaxium.POV.camera.clip.PovCameraClips;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import Glaxium.POV.playback.PovPlaybackContext;
import Glaxium.POV.replay.PovReplaySettings;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.utils.clips.Clip;
import net.minecraft.util.math.MathHelper;

public final class PovNightVisionHelper {
   private PovNightVisionHelper() {
   }

   public static float resolveNightVisionStrength(float tickDelta) {
      PovPlaybackContext.Frame playback = PovPlaybackContext.getActive(tickDelta);
      if (playback != null) {
         return sampleFromReplay(playback.replay(), playback.replayTick());
      } else {
         UIFilmPanel panel = PovReplaySettings.getFilmPanel();
         if (panel != null && panel.getData() != null) {
            int povMode = panel.getController().getPovMode();
            if (povMode != 1 && povMode != 2) {
               Film film = (Film)panel.getData();
               int cursor = panel.getCursor();
               boolean playing = panel.getRunner() != null && panel.getRunner().isRunning();
               float transition = playing ? Math.max(0.0F, Math.min(1.0F, tickDelta)) : 0.0F;
               float filmTick = (float)cursor + transition;
               boolean povEditMode = povMode == 6;
               if (povEditMode) {
                  Replay replay = panel.replayEditor != null ? panel.replayEditor.getReplay() : null;
                  if (replay == null) {
                     replay = film.getFirstPersonReplay();
                  }

                  float rTick = replay != null ? (float)replay.getTick(cursor) + transition : filmTick;
                  return sampleFromReplay(replay, rTick);
               } else {
                  PovCameraClip clip = PovCameraClips.resolve(film, filmTick);
                  if (clip != null) {
                     if (!(Boolean)clip.statusEffects.get()) {
                        return -1.0F;
                     } else {
                        Replay replay = PovCameraClips.resolveReplay(film, clip);
                        float rTick = replay != null ? (float)replay.getTick(cursor) + transition : filmTick;
                        return sampleFromReplay(replay, rTick);
                     }
                  } else if (povMode != 0 && povMode != 3) {
                     return -1.0F;
                  } else {
                     Replay replay = film.getFirstPersonReplay();
                     float rTick = replay != null ? (float)replay.getTick(cursor) + transition : filmTick;
                     return sampleFromReplay(replay, rTick);
                  }
               }
            } else {
               return -1.0F;
            }
         } else {
            return -1.0F;
         }
      }
   }

   private static float sampleFromReplay(Replay replay, float replayTick) {
      if (replay != null && replay.keyframes instanceof ReplayKeyframesPovAccess access) {
         RecordedPovActions actions = access.bbsPov$getActions();
         if (actions == null) {
            return -1.0F;
         } else {
            for (Clip clip : actions.get()) {
               if (clip instanceof StatusEffectsPovActionClip st && st.isActive(replayTick)) {
                  for (StatusEffectEntry entry : st.getEffects()) {
                     String id = entry.getEffectId();
                     if (id != null && (id.equalsIgnoreCase("minecraft:night_vision") || id.equalsIgnoreCase("night_vision"))) {
                        float elapsed = st.getLocalTick(replayTick);
                        if (!entry.isExpired(elapsed)) {
                           float strength = 1.0F;
                           if (entry.isUnlimited()) {
                              return strength;
                           }

                           float totalTicks = (float)(entry.getDurationSeconds() * 20);
                           float remainingTicks = totalTicks - elapsed;
                           if (!(remainingTicks <= 0.0F)) {
                              if (remainingTicks <= 200.0F) {
                                 strength = 0.7F + MathHelper.sin(remainingTicks * (float) Math.PI * 0.2F) * 0.3F;
                                 strength = MathHelper.clamp(strength, 0.0F, 1.0F);
                              }

                              return strength;
                           }
                        }
                     }
                  }
               }

               if (clip instanceof ScreenEffectPovActionClip se && se.isActive(replayTick) && se.hasEffect("night_vision")) {
                  float elapsed = se.getLocalTick(replayTick);
                  boolean isVisible = se.nightVisionVisible.isEmpty() ? true : (Boolean)se.nightVisionVisible.interpolate(elapsed);
                  if (!isVisible) {
                     return 0.0F;
                  }

                  float envelope = PovDarknessHelper.calculateEnvelope(elapsed, (Integer)se.duration.get(), 20.0F);
                  float opacity = se.nightVisionOpacity.isEmpty() ? envelope : (Float)se.nightVisionOpacity.interpolate(elapsed);
                  return MathHelper.clamp(opacity, 0.0F, 1.0F);
               }
            }

            return -1.0F;
         }
      } else {
         return -1.0F;
      }
   }
}
