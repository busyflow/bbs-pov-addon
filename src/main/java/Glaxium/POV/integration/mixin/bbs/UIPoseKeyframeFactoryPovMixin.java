package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.editor.UIPovEditor;
import Glaxium.POV.editor.UIPovHandEditor;
import Glaxium.POV.hand.PovItemPose;
import Glaxium.POV.hand.editor.HandBoneUtils;
import Glaxium.POV.hand.playback.HandStateApplier;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import Glaxium.POV.integration.access.bbs.UIFilmPanelPovAccess;
import Glaxium.POV.mob.BBSMobHandRenderer;
import Glaxium.POV.replay.PovReplaySettings;
import java.util.LinkedHashSet;
import java.util.Set;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.MobFormRenderer;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.forms.renderers.mob.MobRig;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIPoseKeyframeFactory;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIPoseKeyframeFactory.UIPoseFactoryEditor;
import mchorse.bbs_mod.utils.pose.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {UIPoseKeyframeFactory.class},
   remap = false
)
public class UIPoseKeyframeFactoryPovMixin {
   @Shadow
   public UIPoseFactoryEditor poseEditor;

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void bbsPov$filterHandBones(UITrackValue<Pose> track, UIKeyframes editor, CallbackInfo info) {
      UIKeyframeSheet sheet = track != null ? track.sheet : null;
      if (sheet != null && sheet.channel != null && "pov_hand_item_pose".equals(sheet.channel.getId())) {
         this.poseEditor.setPose(track.getValue(), "");
         this.poseEditor.fillGroups(PovItemPose.BONES, false);
      } else if (sheet != null) {
         if (sheet.id == null || !sheet.id.contains("/")) {
            String channelId = sheet.channel != null && sheet.channel.getId() != null ? sheet.channel.getId() : "";
            boolean isHandPose = false;
            if (UIPovHandEditor.isActive()) {
               isHandPose = true;
            } else if (channelId.startsWith("pov_hand_")) {
               isHandPose = true;
            } else if (PovReplaySettings.getFilmPanel() instanceof UIFilmPanelPovAccess access && access.bbsPov$getEditor() != null) {
               UIPovEditor povEditor = access.bbsPov$getEditor();
               if (sheet.form instanceof ModelForm form && form == povEditor.getHandEditorForm()
                  || editor == povEditor.keyframeEditor.view && povEditor.isHandSection()) {
                  isHandPose = true;
               }
            }

            if (isHandPose) {
               MobForm mobForm = null;
               if (sheet.form instanceof MobForm m) {
                  mobForm = m;
               } else if (FormUtils.getForm(sheet.property) instanceof MobForm m) {
                  mobForm = m;
               } else if (PovReplaySettings.getFilmPanel() instanceof UIFilmPanelPovAccess accessx && accessx.bbsPov$getEditor() != null) {
                  UIPovEditor povEditor = accessx.bbsPov$getEditor();
                  Replay replay = povEditor.getReplay();
                  if (replay != null && replay.keyframes instanceof ReplayKeyframesPovAccess rAccess) {
                     mobForm = HandStateApplier.findBaseMobForm(rAccess.bbsPov$getHand(), replay);
                  }
               }

               if (mobForm != null) {
                  MobRig rig = MobFormRenderer.getRig(mobForm);
                  if (rig == null) {
                     MobForm dummyForm = new MobForm();
                     dummyForm.mobID.set((String)mobForm.mobID.get());
                     rig = MobFormRenderer.getRig(dummyForm);
                  }

                  Set<String> handBones = BBSMobHandRenderer.handBoneKeys(mobForm);
                  if (rig != null) {
                     this.poseEditor.setPose(track.getValue(), (String)mobForm.mobID.get());
                     Set<String> hidden = new LinkedHashSet<>();
                     if (!handBones.isEmpty()) {
                        for (String bone : rig.getGroupKeysInHierarchyOrder()) {
                           if (!handBones.contains(bone)) {
                              hidden.add(bone);
                           }
                        }
                     }

                     this.poseEditor.fillGroups(rig, null, false, hidden.isEmpty() ? null : hidden);
                     return;
                  }
               }

               if (sheet.form instanceof ModelForm form && FormUtilsClient.getRenderer(form) instanceof ModelFormRenderer renderer) {
                  ModelInstance model = renderer.getModel();
                  HandBoneUtils.HandBones var32 = HandBoneUtils.collect(model);
                  if (model != null && !var32.depths().isEmpty()) {
                     Set<String> hidden = new LinkedHashSet<>();

                     for (String bonex : model.getModel().getGroupKeysInHierarchyOrder()) {
                        if (!var32.contains(bonex)) {
                           hidden.add(bonex);
                        }
                     }

                     this.poseEditor.fillGroups(model.getModel(), model.getFlippedParts(), false, hidden);
                     return;
                  }

                  return;
               }
            }
         }
      }
   }
}
