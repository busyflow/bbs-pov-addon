package Glaxium.POV.integration.mixin.bbs;

import java.util.List;
import mchorse.bbs_mod.ui.film.UIClips;
import mchorse.bbs_mod.utils.clips.Clip;
import org.joml.Vector3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {UIClips.class},
   remap = false
)
public class UIClipsPovMixin {
   @Shadow
   private boolean canGrab;
   @Shadow
   private boolean grabbing;
   @Shadow
   private List<Clip> grabbedClips;
   @Shadow
   private List<Vector3i> grabbedData;

   @Inject(
      method = {"dragClips"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void bbsPov$guardEmptyGrabbedData(int mouseX, int mouseY, CallbackInfo info) {
      if (this.grabbedClips == null || this.grabbedClips.isEmpty() || this.grabbedData == null || this.grabbedData.isEmpty()) {
         this.grabbing = false;
         this.canGrab = false;
         info.cancel();
      }
   }
}
