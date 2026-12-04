package Glaxium.POV.replay;

import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;

public interface ReplayPovAccess {
   ValueBoolean bbsPov$getOverlayEnabled();

   ValueBoolean bbsPov$getHardcoreLook();

   ValueBoolean bbsPov$getCameraShake();

   ValueBoolean bbsPov$getRealView();

   ValueFloat bbsPov$getRealViewX();

   ValueFloat bbsPov$getRealViewZ();
}
