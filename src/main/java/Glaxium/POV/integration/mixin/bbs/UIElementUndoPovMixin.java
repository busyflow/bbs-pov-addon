package Glaxium.POV.integration.mixin.bbs;

import mchorse.bbs_mod.data.types.MapType;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {UIElement.class},
   remap = false
)
public class UIElementUndoPovMixin {
   @Inject(
      method = {"applyAllUndoData"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$nullGuardApplyAllUndoData(MapType data, CallbackInfo ci) {
      if (data == null) {
         ci.cancel();
      }
   }
}
