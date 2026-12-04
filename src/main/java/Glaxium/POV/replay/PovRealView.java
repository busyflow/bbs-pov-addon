package Glaxium.POV.replay;

import Glaxium.POV.camera.clip.PovCameraClip;
import Glaxium.POV.camera.clip.PovCameraClips;
import Glaxium.POV.playback.PovPlaybackContext;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.film.replays.ReplayListEntry;

public final class PovRealView {
   private static boolean headSuppressed = false;
   private static boolean inventoryPreview = false;

   private PovRealView() {
   }

   public static boolean isHeadSuppressed() {
      return headSuppressed;
   }

   public static void setHeadSuppressed(boolean suppressed) {
      headSuppressed = suppressed;
   }

   public static boolean isInventoryPreview() {
      return inventoryPreview;
   }

   public static void setInventoryPreview(boolean preview) {
      inventoryPreview = preview;
   }

   public static boolean isRealViewActive() {
      PovPlaybackContext.Frame playback = PovPlaybackContext.getActive();
      if (playback != null) {
         Film film = playback.film();
         float filmTick = (float)playback.filmTick();
         PovCameraClip clip = PovCameraClips.resolve(film, filmTick);
         if (clip != null) {
            Replay clipReplay = PovCameraClips.resolveReplay(film, clip);
            if (PovCameraClip.isFirstPerson(clipReplay, playback.replayTick()) && isRealViewEnabled(clipReplay)) {
               return true;
            }
         }

         if (playback.replay() instanceof ReplayPovAccess access && (Boolean)access.bbsPov$getRealView().get()) {
            return true;
         }

         return false;
      } else {
         UIFilmPanel panel = PovReplaySettings.getFilmPanel();
         if (panel != null && panel.getData() != null) {
            int povMode = panel.getController().getPovMode();
            if (povMode == 6) {
               Replay replay = panel.replayEditor != null ? panel.replayEditor.getReplay() : null;
               if (replay == null && panel.replayEditor != null && panel.replayEditor.replaysList != null) {
                  ReplayListEntry entry = (ReplayListEntry)panel.replayEditor.replaysList.replays.getCurrentFirst();
                  if (entry != null) {
                     replay = entry.replay;
                  }
               }

               float filmTickx = panel.getRunner() != null && panel.getRunner().isRunning() ? (float)panel.getRunner().ticks : (float)panel.getCursor();
               float replayTick = replay != null ? (float)replay.getTick((int)filmTickx) + (filmTickx - (float)((int)filmTickx)) : filmTickx;
               return PovCameraClip.isFirstPerson(replay, replayTick) && isRealViewEnabled(replay);
            } else {
               Film filmx = (Film)panel.getData();
               float filmTickx = panel.getRunner() != null && panel.getRunner().isRunning() ? (float)panel.getRunner().ticks : (float)panel.getCursor();
               PovCameraClip clipx = PovCameraClips.resolve(filmx, filmTickx);
               if (clipx != null) {
                  Replay clipReplay = PovCameraClips.resolveReplay(filmx, clipx);
                  float replayTick = clipReplay != null ? (float)clipReplay.getTick((int)filmTickx) + (filmTickx - (float)((int)filmTickx)) : filmTickx;
                  if (PovCameraClip.isFirstPerson(clipReplay, replayTick) && isRealViewEnabled(clipReplay)) {
                     return true;
                  }
               }

               return false;
            }
         } else {
            return false;
         }
      }
   }

   public static boolean isRealViewEnabled(Replay replay) {
      if (replay instanceof ReplayPovAccess access && (Boolean)access.bbsPov$getRealView().get()) {
         return true;
      }

      return false;
   }

   public static boolean isRealViewActor(Film film, Replay replay, float filmTick, int povMode) {
      if (replay == null) {
         return false;
      } else if (povMode != 6) {
         PovCameraClip clip = PovCameraClips.resolve(film, filmTick);
         float replayTick = (float)replay.getTick((int)filmTick) + (filmTick - (float)((int)filmTick));
         return clip != null && clip.headLook.get() && PovCameraClip.isFirstPerson(replay, replayTick) && isRealViewEnabled(replay)
            ? replay == PovCameraClips.resolveReplay(film, clip)
            : false;
      } else {
         float replayTick = (float)replay.getTick((int)filmTick) + (filmTick - (float)((int)filmTick));
         return PovCameraClip.isFirstPerson(replay, replayTick) && isRealViewEnabled(replay);
      }
   }
}
