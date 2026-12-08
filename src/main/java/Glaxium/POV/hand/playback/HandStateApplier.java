package Glaxium.POV.hand.playback;

import Glaxium.POV.bodypart.PovBodyPartPlayback;
import Glaxium.POV.camera.clip.PovCameraClips;
import Glaxium.POV.editor.UIPovHandEditor;
import Glaxium.POV.hand.HandState;
import Glaxium.POV.hand.RecordedHandData;
import Glaxium.POV.mob.BBSMobHandConfig;
import Glaxium.POV.mob.BBSMobHandRenderer;
import Glaxium.POV.mob.MobHandProvider;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.model.ArmorSlot;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.utils.colors.Color;
import mchorse.bbs_mod.utils.pose.Pose;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class HandStateApplier {
   private HandStateApplier() {
   }

   public static MobForm findBaseMobForm(RecordedHandData data, Replay replay) {
      if (data != null && data.baseForm.get() != null) {
         Form root = FormUtils.getRoot((Form)data.baseForm.get());
         if (root instanceof MobForm mob && mob.mobID.get() != null && !((String)mob.mobID.get()).isBlank()) {
            return mob;
         }

         if (root instanceof ModelForm mf && mf.model.get() != null && !((String)mf.model.get()).isBlank()) {
            return null;
         }
      }

      Form source = replay == null ? null : (Form)replay.form.get();
      if ((source == null ? null : FormUtils.getRoot(source)) instanceof MobForm mob && mob.mobID.get() != null && !((String)mob.mobID.get()).isBlank()) {
         return mob;
      }

      return null;
   }

   public static boolean isEntityId(String value) {
      if (value != null && !value.isBlank()) {
         Identifier id = Identifier.tryParse(value);
         return id != null && Registries.ENTITY_TYPE.containsId(id);
      } else {
         return false;
      }
   }

   public static void inheritReplayModel(RecordedHandData data, HandState state, Replay replay, UIFilmPanel panel) {
      MobForm baseMob = findBaseMobForm(data, replay);
      if (baseMob != null) {
         boolean hasExplicitModelKeyframe = data != null && !data.model.isEmpty();
         if (!hasExplicitModelKeyframe || state.model == null || state.model.isBlank() || "player".equals(state.model)) {
            state.model = (String)baseMob.mobID.get();
         }

         if (isEntityId(state.model) || baseMob.mobID.get() != null && state.model.equals(baseMob.mobID.get())) {
            if (state.texture == null && state.model.equals(baseMob.mobID.get())) {
               state.texture = (Link)baseMob.texture.get();
            }

            if (state.colorOverlay == null && baseMob.overlayColor.get() != null) {
               state.colorOverlay = ((Color)baseMob.overlayColor.get()).copy();
            }

            if (baseMob.pose.get() != null && state.pose.transforms.isEmpty() && state.model.equals(baseMob.mobID.get())) {
               state.pose.copy((Pose)baseMob.pose.get());
            }

            return;
         }
      }

      ModelForm baseModelForm = null;
      if (data != null
         && data.baseForm.get() != null
         && FormUtils.getRoot((Form)data.baseForm.get()) instanceof ModelForm mf
         && mf.model.get() != null
         && !((String)mf.model.get()).isBlank()) {
         baseModelForm = mf;
      }

      if (baseModelForm == null) {
         IEntity entity = null;
         if (panel != null) {
            Film film = (Film)panel.getData();
            int selector = PovCameraClips.indexOfReplay(film, replay);
            if (selector >= 0) {
               entity = (IEntity)panel.getController().getEntities().get(selector);
            }
         }

         Form source = entity == null ? (replay != null ? (Form)replay.form.get() : null) : entity.getForm();
         if ((source == null ? null : FormUtils.getRoot(source)) instanceof ModelForm mf && mf.model.get() != null && !((String)mf.model.get()).isBlank()) {
            baseModelForm = mf;
         }
      }

      if (baseModelForm == null) {
         if (state.model == null || state.model.isBlank()) {
            state.model = "player/steve";
         }

         if (state.texture == null) {
            if (replay != null && replay.properties != null && replay.properties.get("texture") instanceof mchorse.bbs_mod.utils.keyframes.KeyframeChannel<?> texChannel && !texChannel.isEmpty()) {
               float t = panel != null ? panel.getCursor() : 0.0F;
               Object val = texChannel.interpolate(t);
               if (val instanceof Link linkVal) {
                  state.texture = linkVal;
               }
            }

            if (state.texture == null && replay != null && replay.form.get() != null) {
               Form rootForm = FormUtils.getRoot((Form)replay.form.get());
               if (rootForm != null && rootForm.get("texture") instanceof mchorse.bbs_mod.settings.values.core.ValueLink vl && vl.get() != null) {
                  state.texture = vl.get();
               }
            }
         }
      } else {
         if (state.model == null || state.model.isBlank()) {
            String model = (String)baseModelForm.model.get();
            if (model != null && !model.isBlank()) {
               state.model = model;
            } else {
               state.model = "player/steve";
            }
         }

         if (state.texture == null) {
            if (replay != null && replay.properties != null && replay.properties.get("texture") instanceof mchorse.bbs_mod.utils.keyframes.KeyframeChannel<?> texChannel && !texChannel.isEmpty()) {
               float t = panel != null ? panel.getCursor() : 0.0F;
               Object val = texChannel.interpolate(t);
               if (val instanceof Link linkVal) {
                  state.texture = linkVal;
               }
            }

            if (state.texture == null) {
               state.texture = state.model.equals(baseModelForm.model.get()) ? (Link)baseModelForm.texture.get() : null;
            }
         }

         if (state.color == null && baseModelForm.color.get() != null) {
            state.color = ((Color)baseModelForm.color.get()).copy();
         }

         if (state.colorOverlay == null && baseModelForm.overlayColor.get() != null) {
            state.colorOverlay = ((Color)baseModelForm.overlayColor.get()).copy();
         }

         if (baseModelForm.pose.get() != null && state.pose.transforms.isEmpty()) {
            state.pose.copy((Pose)baseModelForm.pose.get());
         }
      }
   }

   public static void applyForm(ModelForm form, HandState state, RecordedHandData data, float tick) {
      RecordedHandData.ensureOverlays(form);
      form.visible.set(true);
      form.model.set(state.model != null && !state.model.isBlank() ? state.model : "player/steve");
      form.texture.set(state.texture);
      form.color.set(state.color != null ? state.color.copy() : Color.white());
      form.overlayColor.set(state.colorOverlay != null ? state.colorOverlay.copy() : new Color(1.0F, 1.0F, 1.0F, 0.0F));
      String rightBone = "right_arm";
      String leftBone = "left_arm";
      if (FormUtilsClient.getRenderer(form) instanceof ModelFormRenderer modelRenderer) {
         ModelInstance model = modelRenderer.getModel();
         if (model != null) {
            rightBone = getBone(model.getFpMain(), rightBone);
            leftBone = getBone(model.getFpOffhand(), leftBone);
         }
      }

      Pose pose = state.pose.copy();
      if (data != null && !data.rightPose.isEmpty()) {
         pose.transforms.put(rightBone, copyPose(state.rightPose));
      }

      if (data != null && !data.leftPose.isEmpty()) {
         pose.transforms.put(leftBone, copyPose(state.leftPose));
      }

      form.pose.set(pose);
      if (!UIPovHandEditor.isActive()) {
         data.applyPoseTracks(form, tick);
         if (data != null && data.baseForm.get() != null) {
            Form root = FormUtils.getRoot((Form)data.baseForm.get());
            if (root != null) {
               PovBodyPartPlayback.sync(form, root);
            }
         }

         data.applyBodyPartTracks(form, tick);
         PovBodyPartPlayback.syncHoverFrame(form);
      } else {
         Form preview = UIPovHandEditor.getActive() != null ? UIPovHandEditor.getActive().getPreviewForm() : null;
         if (preview != null) {
            Form root = FormUtils.getRoot(preview);
            if (root != null) {
               PovBodyPartPlayback.sync(form, root);
            }
         }
      }
   }

   public static void applyMobForm(MobForm form, MobForm base, HandState state, RecordedHandData data, float tick) {
      form.visible.set(true);
      String mobId = isEntityId(state.model) ? state.model : (base != null ? (String)base.mobID.get() : "minecraft:pig");
      form.mobID.set(mobId);
      form.mobNBT.set(base != null ? (String)base.mobNBT.get() : "");
      form.slim.set(base != null ? (Boolean)base.slim.get() : false);
      form.texture
         .set(state.texture != null && base != null && mobId.equals(base.mobID.get()) ? state.texture : (state.texture != null ? state.texture : null));
      form.overlayColor.set(state.colorOverlay != null ? state.colorOverlay.copy() : new Color(1.0F, 1.0F, 1.0F, 0.0F));
      String rightBone = "right_front_leg";
      String leftBone = "left_front_leg";
      MobHandProvider provider = BBSMobHandConfig.get(mobId);
      if (provider != null) {
         ArmorSlot main = provider.getSlot(Hand.MAIN_HAND);
         ArmorSlot off = provider.getSlot(Hand.OFF_HAND);
         if (main != null && main.group != null && !main.group.isEmpty()) {
            rightBone = BBSMobHandRenderer.boneKey(form, main.group);
         }

         if (off != null && off.group != null && !off.group.isEmpty()) {
            leftBone = BBSMobHandRenderer.boneKey(form, off.group);
         }
      }

      Pose pose = state.pose.copy();
      if (data != null && !data.rightPose.isEmpty()) {
         pose.transforms.put(rightBone, copyPose(state.rightPose));
      }

      if (data != null && !data.leftPose.isEmpty()) {
         pose.transforms.put(leftBone, copyPose(state.leftPose));
      }

      form.pose.set(pose);
      if (data != null && !UIPovHandEditor.isActive()) {
         data.applyPoseTracks(form, tick);
         if (data != null && data.baseForm.get() != null) {
            Form root = FormUtils.getRoot((Form)data.baseForm.get());
            if (root != null) {
               PovBodyPartPlayback.sync(form, root);
            }
         } else if (base != null) {
            PovBodyPartPlayback.sync(form, base);
         }

         data.applyBodyPartTracks(form, tick);
         PovBodyPartPlayback.syncHoverFrame(form);
      } else {
         Form preview = UIPovHandEditor.getActive() != null ? UIPovHandEditor.getActive().getPreviewForm() : null;
         if (preview != null) {
            Form root = FormUtils.getRoot(preview);
            if (root != null) {
               PovBodyPartPlayback.sync(form, root);
            }
         } else if (base != null) {
            PovBodyPartPlayback.sync(form, base);
         }
      }
   }

   private static String getBone(ArmorSlot slot, String fallback) {
      return slot != null && slot.group != null && !slot.group.isBlank() ? slot.group : fallback;
   }

   public static HandState createDefaultHandEditorState(RecordedHandData data, Replay replay) {
      HandState state = new HandState();
      state.visible = true;
      state.rightHandVisible = true;
      state.leftHandVisible = true;
      String model = null;
      Link texture = null;
      Form activeForm = UIPovHandEditor.getActive() != null ? UIPovHandEditor.getActive().getPreviewForm() : null;
      if (activeForm == null && data != null) {
         activeForm = (Form)data.baseForm.get();
      }

      label93:
      if (activeForm != null) {
         Form root = FormUtils.getRoot(activeForm);
         if (root instanceof MobForm mob && mob.mobID.get() != null && !((String)mob.mobID.get()).isBlank()) {
            model = (String)mob.mobID.get();
            texture = (Link)mob.texture.get();
            if (mob.overlayColor.get() != null) {
               state.colorOverlay = ((Color)mob.overlayColor.get()).copy();
            }

            if (mob.pose.get() != null) {
               state.pose.copy((Pose)mob.pose.get());
            }
            break label93;
         }

         if (root instanceof ModelForm mf && mf.model.get() != null && !((String)mf.model.get()).isBlank()) {
            model = (String)mf.model.get();
            texture = (Link)mf.texture.get();
            if (mf.color.get() != null) {
               state.color = ((Color)mf.color.get()).copy();
            }

            if (mf.overlayColor.get() != null) {
               state.colorOverlay = ((Color)mf.overlayColor.get()).copy();
            }

            if (mf.pose.get() != null) {
               state.pose.copy((Pose)mf.pose.get());
            }
         }
      }

      label85:
      if ((model == null || model.isBlank()) && replay != null && replay.form.get() != null) {
         Form rootx = FormUtils.getRoot((Form)replay.form.get());
         if (rootx instanceof MobForm mob && mob.mobID.get() != null && !((String)mob.mobID.get()).isBlank()) {
            model = (String)mob.mobID.get();
            texture = (Link)mob.texture.get();
            break label85;
         }

         if (rootx instanceof ModelForm mf && mf.model.get() != null && !((String)mf.model.get()).isBlank()) {
            model = (String)mf.model.get();
            texture = (Link)mf.texture.get();
            if (state.color == null && mf.color.get() != null) {
               state.color = ((Color)mf.color.get()).copy();
            }

            if (state.colorOverlay == null && mf.overlayColor.get() != null) {
               state.colorOverlay = ((Color)mf.overlayColor.get()).copy();
            }
         }
      }

      if (model == null || model.isBlank()) {
         model = "player/steve";
         texture = RecordedHandData.DEFAULT_TEXTURE;
      }

      state.model = model;
      state.texture = texture;
      return state;
   }

   private static PoseTransform copyPose(PoseTransform source) {
      PoseTransform copy = new PoseTransform();
      copy.copy(source);
      return copy;
   }
}
