package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.config.PovSettings;
import mchorse.bbs_mod.ui.framework.elements.utils.Batcher2D;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.renderers.InputRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {InputRenderer.class},
   remap = false
)
public abstract class InputRendererPovMixin {
   @Redirect(
      method = {"renderMouse"},
      at = @At(
         value = "INVOKE",
         target = "Lmchorse/bbs_mod/ui/framework/elements/utils/Batcher2D;icon(Lmchorse/bbs_mod/ui/utils/icons/Icon;FF)V"
      )
   )
   private void bbsPov$renderTutorialMouseCursor(Batcher2D batcher, Icon icon, float x, float y) {
      if (PovSettings.cursorTexture != null && PovSettings.cursorTexture.get() != null) {
         batcher.getContext().getMatrices().push();
         batcher.getContext().getMatrices().translate(x, y, 0.0F);
         float scale = PovSettings.getCursorDefaultScale();
         batcher.getContext().getMatrices().scale(scale, scale, 1.0F);
         PovSettings.renderCursor(batcher);
         batcher.flush();
         batcher.getContext().getMatrices().pop();
      } else {
         batcher.icon(icon, x, y);
      }
   }
}
