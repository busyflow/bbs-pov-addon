package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.editor.UIPovHandEditor;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIKeyframeFactory;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UINumericKeyframeFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {UINumericKeyframeFactory.class},
   remap = false
)
public abstract class UINumericKeyframeFactoryPovMixin extends UIKeyframeFactory {
   public UINumericKeyframeFactoryPovMixin(UITrackValue track, UIKeyframes editor) {
      super(track, editor);
   }

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void bbsPov$removeHandles(UITrackValue track, UIKeyframes editor, CallbackInfo info) {
      if (UIPovHandEditor.isActive() && this.scroll != null && this.scroll.getChildren().size() > 2) {
         this.scroll.remove((UIElement)this.scroll.getChildren().get(2));
      }
   }
}
