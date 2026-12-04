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
import java.util.Iterator;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.utils.clips.Clip;
import net.minecraft.util.math.MathHelper;

public final class PovDarknessHelper {
   public static final float DEFAULT_RADIUS = 15.0F;

   private PovDarknessHelper() {
   }

   public static float resolveDarknessFactor(float tickDelta) {
      PovDarknessHelper.Sample sample = resolve(tickDelta);
      return sample != null ? sample.fogFactor : -1.0F;
   }

   public static float resolveDarknessLightFactor(float tickDelta) {
      PovDarknessHelper.Sample sample = resolve(tickDelta);
      return sample != null ? sample.lightFactor : -1.0F;
   }

   public static float resolveDarknessRadius(float tickDelta) {
      PovDarknessHelper.Sample sample = resolve(tickDelta);
      return sample != null ? sample.radius : 15.0F;
   }

   private static PovDarknessHelper.Sample resolve(float tickDelta) {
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
                        return null;
                     } else {
                        Replay replay = PovCameraClips.resolveReplay(film, clip);
                        float rTick = replay != null ? (float)replay.getTick(cursor) + transition : filmTick;
                        return sampleFromReplay(replay, rTick);
                     }
                  } else if (povMode != 0 && povMode != 3) {
                     return null;
                  } else {
                     Replay replay = film.getFirstPersonReplay();
                     float rTick = replay != null ? (float)replay.getTick(cursor) + transition : filmTick;
                     return sampleFromReplay(replay, rTick);
                  }
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static PovDarknessHelper.Sample sampleFromReplay(Replay replay, float replayTick) {
      if (replay != null && replay.keyframes instanceof ReplayKeyframesPovAccess access) {
         RecordedPovActions actions = access.bbsPov$getActions();
         if (actions == null) {
            return null;
         } else {
            Iterator var4 = actions.get().iterator();

            float elapsed;
            float fadeIn;
            float fadeOut;
            label76:
            while (true) {
               if (!var4.hasNext()) {
                  return null;
               }

               Clip clip = (Clip)var4.next();
               if (clip instanceof StatusEffectsPovActionClip st && st.isActive(replayTick)) {
                  for (StatusEffectEntry entry : st.getEffects()) {
                     String id = entry.getEffectId();
                     if (id != null && (id.equalsIgnoreCase("minecraft:darkness") || id.equalsIgnoreCase("darkness"))) {
                        elapsed = st.getLocalTick(replayTick);
                        if (!entry.isExpired(elapsed)) {
                           fadeIn = MathHelper.clamp(elapsed / 22.0F, 0.0F, 1.0F);
                           fadeOut = 1.0F;
                           if (entry.isUnlimited()) {
                              break label76;
                           }

                           float totalTicks = (float)(entry.getDurationSeconds() * 20);
                           float remainingTicks = totalTicks - elapsed;
                           if (!(remainingTicks <= 0.0F)) {
                              fadeOut = MathHelper.clamp(remainingTicks / 22.0F, 0.0F, 1.0F);
                              break label76;
                           }
                        }
                     }
                  }
               }

               if (clip instanceof ScreenEffectPovActionClip se && se.isActive(replayTick) && se.hasEffect("darkness")) {
                  float elapsedx = se.getLocalTick(replayTick);
                  boolean isVisible = se.darknessVisible.isEmpty() ? true : (Boolean)se.darknessVisible.interpolate(elapsedx);
                  if (isVisible) {
                     float envelope = calculateEnvelope(elapsedx, (Integer)se.duration.get(), 22.0F);
                     elapsed = se.darknessOpacity.isEmpty() ? envelope : (Float)se.darknessOpacity.interpolate(elapsedx);
                     fadeIn = se.darknessRadius.isEmpty() ? 15.0F : (Float)se.darknessRadius.interpolate(elapsedx);
                     fadeOut = MathHelper.clamp(elapsed, 0.0F, 1.0F);
                     float pulse = 0.2F + 0.2F * (float)Math.sin((double)elapsedx * 0.05235987755982988);
                     float lightFactor = MathHelper.clamp(fadeOut * pulse, 0.0F, 0.4F);
                     return new PovDarknessHelper.Sample(fadeOut, lightFactor, Math.max(1.0F, fadeIn));
                  }
               }
            }

            float factor = Math.min(fadeIn, fadeOut);
            float pulse = 0.3F + 0.7F * (0.5F + 0.5F * (float)Math.cos((double)elapsed * 0.05235987755982988));
            float lightFactor = MathHelper.clamp(factor * pulse, 0.0F, 1.0F);
            return new PovDarknessHelper.Sample(factor, lightFactor, 15.0F);
         }
      } else {
         return null;
      }
   }

   public static float calculateEnvelope(float elapsed, int duration, float defaultFadeDuration) {
      if (duration > 0 && !(elapsed < 0.0F) && !(elapsed > (float)duration)) {
         float fadeDuration = defaultFadeDuration;
         if ((float)duration < defaultFadeDuration * 2.0F) {
            fadeDuration = Math.max(1.0F, (float)duration / 2.0F);
         }

         float in = elapsed < fadeDuration ? elapsed / fadeDuration : 1.0F;
         float remaining = (float)duration - elapsed;
         float out = remaining < fadeDuration ? remaining / fadeDuration : 1.0F;
         return MathHelper.clamp(Math.min(in, out), 0.0F, 1.0F);
      } else {
         return 0.0F;
      }
   }

   private static record Sample(float fogFactor, float lightFactor, float radius) {
   }
}
