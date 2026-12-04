package Glaxium.POV.utils;

import Glaxium.POV.playback.PovPlaybackContext;
import Glaxium.POV.replay.PovReplaySettings;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.camera.controller.RunnerCameraController;

public final class PovEffectSuppression {
   private PovEffectSuppression() {
   }

   public static boolean isBbsActive() {
      return PovPlaybackContext.getActive() == null && PovReplaySettings.getFilmPanel() == null
         ? BBSModClient.getCameraController().getCurrent() instanceof RunnerCameraController
         : true;
   }
}
