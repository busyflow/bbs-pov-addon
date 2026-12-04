package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.editor.UIPovHandEditor;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIMobFormPanel;
import mchorse.bbs_mod.ui.forms.editors.panels.widgets.UIModelPoseEditor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {UIMobFormPanel.class},
   remap = false
)
public class UIMobFormPanelPovMixin {
   @Shadow
   public UIModelPoseEditor poseEditor;

   @Inject(
      method = {"startEdit(Lmchorse/bbs_mod/forms/forms/MobForm;)V"},
      at = {@At("TAIL")}
   )
   private void bbsPov$filterMobPoseEditor(MobForm form, CallbackInfo info) {
      if (UIPovHandEditor.isActive()) {
         UIPovHandEditor editor = UIPovHandEditor.getActive();
         if (editor != null && form == editor.getRootForm()) {
            UIPovHandEditor.filterMobPoseEditor(this.poseEditor, form);
         }
      }
   }
}
