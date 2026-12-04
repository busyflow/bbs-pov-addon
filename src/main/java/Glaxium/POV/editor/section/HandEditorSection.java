package Glaxium.POV.editor.section;

import Glaxium.POV.editor.UIPovEditor;
import Glaxium.POV.hand.RecordedHandData;
import Glaxium.POV.hand.editor.HandBoneUtils;
import Glaxium.POV.hand.editor.PovHandPicking;
import Glaxium.POV.hand.playback.HandStateApplier;
import Glaxium.POV.hand.render.PovHandMatrices;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import Glaxium.POV.mob.BBSMobHandRenderer;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.BBSSettings;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.film.replays.tracks.TrackCatalog;
import mchorse.bbs_mod.film.replays.tracks.TrackId;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.settings.values.base.BaseValueBasic;
import mchorse.bbs_mod.settings.values.core.ValuePose;
import mchorse.bbs_mod.settings.values.core.ValueTransform;
import mchorse.bbs_mod.ui.film.replays.UIReplaysEditor;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeEditor;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet.Section;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIPoseKeyframeFactory;
import mchorse.bbs_mod.ui.utils.Area;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.colors.Color;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import mchorse.bbs_mod.utils.pose.Pose;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;

public final class HandEditorSection implements PovEditorSection {
   public static final HandEditorSection INSTANCE = new HandEditorSection();

   private HandEditorSection() {
   }

   @Override
   public void fillSheets(UIPovEditor editor, boolean resetView) {
      Replay replay = editor.getReplay();
      if (replay != null) {
         ModelForm handForm = editor.getHandEditorForm();
         if (replay.keyframes instanceof ReplayKeyframesPovAccess access) {
            RecordedHandData hand = access.bbsPov$getHand();
            if (hand != null) {
               RecordedHandData.ensureOverlays(handForm);
               Form baseForm = this.baseForm(editor, hand);
               MobForm mobBase = baseForm instanceof MobForm m ? m : null;
               if (mobBase == null
                  && editor.getReplay() != null
                  && editor.getReplay().form.get() != null
                  && FormUtils.getRoot((Form)editor.getReplay().form.get()) instanceof MobForm mx) {
                  mobBase = mx;
               }

               MobForm handMob = editor.getHandEditorMobForm();
               String currentHandModel = this.currentModel(editor, hand);
               boolean isMobHand = HandStateApplier.isEntityId(currentHandModel) || mobBase != null;
               Form poseForm = (Form)(isMobHand ? handMob : handForm);
               if (!isMobHand) {
                  handForm.model.set(currentHandModel);
                  handForm.texture.set(this.currentTexture(editor, hand));
                  handForm.boneTracks.set(true);
               } else {
                  String mobId = currentHandModel != null && !currentHandModel.isBlank() && HandStateApplier.isEntityId(currentHandModel)
                     ? currentHandModel
                     : (
                        mobBase != null && mobBase.mobID.get() != null && !((String)mobBase.mobID.get()).isBlank()
                           ? (String)mobBase.mobID.get()
                           : "minecraft:pig"
                     );
                  handMob.mobID.set(mobId);
                  if (mobBase != null) {
                     handMob.mobNBT.set(mobBase.mobNBT.get() != null ? (String)mobBase.mobNBT.get() : "");
                     handMob.slim.set((Boolean)mobBase.slim.get());
                     handMob.texture.set((Link)mobBase.texture.get());
                     handMob.overlayColor.set(this.currentColorOverlay(editor, hand));
                     handMob.pose.set(mobBase.pose.get() != null ? ((Pose)mobBase.pose.get()).copy() : new Pose());
                  } else {
                     handMob.mobNBT.set("");
                     handMob.slim.set(false);
                     handMob.texture.set(null);
                     handMob.overlayColor.set(this.currentColorOverlay(editor, hand));
                     handMob.pose.set(new Pose());
                  }

                  handMob.poseOverlay.set(new Pose());
               }

               if (!hand.color.isEmpty()) {
                  Color col = ((Color)hand.color.interpolate((float)editor.getReplayTick(), Color.white())).copy();
                  handForm.color.set(col.copy());
               } else {
                  label273: {
                     if (baseForm instanceof ModelForm mf && mf.color.get() != null) {
                        handForm.color.set(((Color)mf.color.get()).copy());
                        break label273;
                     }

                     if (mobBase != null && mobBase.overlayColor.get() != null) {
                        handForm.color.set(Color.white());
                     } else {
                        handForm.color.set(Color.white());
                     }
                  }
               }

               if (!hand.colorOverlay.isEmpty()) {
                  Color overlayCol = ((Color)hand.colorOverlay.interpolate((float)editor.getReplayTick(), new Color(1.0F, 1.0F, 1.0F, 0.0F))).copy();
                  handForm.overlayColor.set(overlayCol.copy());
                  handMob.overlayColor.set(overlayCol.copy());
               } else {
                  label274: {
                     if (baseForm instanceof ModelForm mf && mf.overlayColor.get() != null) {
                        handForm.overlayColor.set(((Color)mf.overlayColor.get()).copy());
                        handMob.overlayColor.set(((Color)mf.overlayColor.get()).copy());
                        break label274;
                     }

                     if (mobBase != null && mobBase.overlayColor.get() != null) {
                        handForm.overlayColor.set(((Color)mobBase.overlayColor.get()).copy());
                        handMob.overlayColor.set(((Color)mobBase.overlayColor.get()).copy());
                     } else {
                        handForm.overlayColor.set(new Color(1.0F, 1.0F, 1.0F, 0.0F));
                        handMob.overlayColor.set(new Color(1.0F, 1.0F, 1.0F, 0.0F));
                     }
                  }
               }

               label210:
               if (!isMobHand) {
                  if (baseForm instanceof ModelForm mf && mf.pose.get() != null) {
                     handForm.pose.set(((Pose)mf.pose.get()).copy());
                     break label210;
                  }

                  handForm.pose.set(new Pose());
               }

               boolean isArmless = isMobHand && BBSMobHandRenderer.handBoneKeys(handMob).isEmpty();
               boolean isSingleArm = isMobHand && BBSMobHandRenderer.isSingleArmMob(handMob);
               Section appearanceSection = new Section("pov_hand_section/appearance", IKey.constant("Appearance"), Icons.MORPH, 4243455);
               Section handsSection = new Section("pov_hand_section/hands", IKey.constant("Hands"), Icons.POSE, 16746530);
               Section motionSection = new Section("pov_hand_section/motion", IKey.constant("Motion"), Icons.ACTION, 11895039);
               UIKeyframeSheet visibleSheet = editor.addSheetWithColor(
                  "Visible",
                  hand.visible,
                  Icons.VISIBLE,
                  UIReplaysEditor.getColor("visible"),
                  isMobHand ? handMob.visible : handForm.visible,
                  () -> hand.visible.interpolate((float)editor.getReplayTick(), true)
               );
               visibleSheet.form(poseForm);
               visibleSheet.section = appearanceSection;
               BaseValueBasic modelProperty = isMobHand ? handMob.mobID : handForm.model;
               UIKeyframeSheet modelSheet = editor.addSheetWithColor(
                  "Model", hand.model, Icons.MORPH, UIReplaysEditor.getColor("model"), modelProperty, () -> this.currentModel(editor, hand)
               );
               modelSheet.form(poseForm);
               modelSheet.section = appearanceSection;
               BaseValueBasic textureProperty = isMobHand ? handMob.texture : handForm.texture;
               UIKeyframeSheet textureSheet = editor.addSheetWithColor(
                  "Texture", hand.texture, Icons.IMAGE, UIReplaysEditor.getColor("texture"), textureProperty, () -> this.currentTexture(editor, hand)
               );
               textureSheet.form(poseForm);
               textureSheet.section = appearanceSection;
               if (!isMobHand) {
                  UIKeyframeSheet colorSheet = editor.addSheetWithColor(
                     "Color", hand.color, Icons.COLOR, UIReplaysEditor.getColor("color"), handForm.color, () -> this.currentColor(editor, hand)
                  );
                  colorSheet.form(poseForm);
                  colorSheet.section = appearanceSection;
                  UIKeyframeSheet colorOverlaySheet = editor.createSheetWithColor(
                     "Color Overlay",
                     hand.colorOverlay,
                     Icons.COLOR,
                     UIReplaysEditor.getColor("color_overlay"),
                     handForm.overlayColor,
                     () -> TrackCatalog.opaqueOverlaySeed(this.currentColorOverlay(editor, hand))
                  );
                  colorOverlaySheet.form(poseForm);
                  colorOverlaySheet.section = appearanceSection;
               }

               UIKeyframeSheet cameraOffsetSheet = editor.addSheetWithColor(
                  "Camera Offset",
                  hand.cameraOffset,
                  Icons.LAYOUT,
                  UIReplaysEditor.getColor("transform"),
                  () -> ((Transform)hand.cameraOffset.interpolate((float)editor.getReplayTick(), new Transform())).copy()
               );
               cameraOffsetSheet.form(handForm);
               cameraOffsetSheet.section = appearanceSection;
               if (!isArmless) {
                  ValuePose poseProperty = isMobHand ? handMob.pose : handForm.pose;
                  Pose defaultPose = poseProperty.get() != null ? ((Pose)poseProperty.get()).copy() : new Pose();
                  UIKeyframeSheet poseSheet = editor.createSheetWithColor(
                     "Pose",
                     hand.pose,
                     Icons.POSE,
                     UIReplaysEditor.getColor("pose"),
                     poseProperty,
                     () -> ((Pose)hand.pose.interpolate((float)editor.getReplayTick(), defaultPose)).copy()
                  );
                  poseSheet.form(poseForm);
                  poseSheet.section = handsSection;
                  if ((Boolean)BBSSettings.recordingOverlays.get()) {
                     String overlayKey = "pose_overlay";
                     KeyframeChannel<Pose> overlayChannel = hand.getOrCreatePoseOverlay(poseForm, overlayKey);
                     if (overlayChannel != null) {
                        UIKeyframeSheet overlaySheet = new UIKeyframeSheet(
                           overlayKey,
                           IKey.constant(overlayKey),
                           UIReplaysEditor.getColor(overlayKey),
                           overlayChannel,
                           isMobHand ? handMob.poseOverlay : handForm.poseOverlay
                        );
                        overlaySheet.icon(Icons.POSE).form(poseForm);
                        overlaySheet.seed(() -> ((Pose)overlayChannel.interpolate((float)editor.getReplayTick(), new Pose())).copy());
                        overlaySheet.setParent(poseSheet);
                        editor.addPendingSheet(overlaySheet);
                     }

                     int additional = isMobHand ? 0 : (Integer)BBSSettings.recordingPoseOverlays.get();

                     for (int k = 0; k < additional; k++) {
                        String addKey = "pose_overlay" + k;
                        KeyframeChannel<Pose> addChannel = hand.getOrCreatePoseOverlay(handForm, addKey);
                        BaseValueBasic property = FormUtils.getProperty(handForm, addKey);
                        if (addChannel != null && property != null) {
                           UIKeyframeSheet addSheet = new UIKeyframeSheet(addKey, IKey.constant(addKey), UIReplaysEditor.getColor(addKey), addChannel, property);
                           addSheet.icon(Icons.POSE).form(handForm);
                           addSheet.seed(() -> ((Pose)addChannel.interpolate((float)editor.getReplayTick(), new Pose())).copy());
                           addSheet.setParent(poseSheet);
                           editor.addPendingSheet(addSheet);
                        }
                     }
                  }
               }

               int color = 0;
               handForm.model.set(currentHandModel);
               ModelInstance model = ModelFormRenderer.getModel(handForm);
               if ((model == null || model.getModel() == null) && baseForm instanceof ModelForm mf) {
                  model = ModelFormRenderer.getModel(mf);
               }

               if ((model == null || model.getModel() == null) && BBSModClient.getModels() != null) {
                  model = BBSModClient.getModels().getModel(currentHandModel);
                  if (model == null || model.getModel() == null) {
                     model = BBSModClient.getModels().getModel("player/steve");
                  }
               }

               Pose defaultItemPose = handForm.pose.get() != null ? (Pose)handForm.pose.get() : new Pose();
               UIKeyframeSheet itemPoseSheet = editor.createSheetWithColor(
                  "Item Pose",
                  hand.itemPose,
                  Icons.BLOCK,
                  UIReplaysEditor.getColor("pose"),
                  handForm.pose,
                  () -> ((Pose)hand.itemPose.interpolate((float)editor.getReplayTick(), defaultItemPose)).copy()
               );
               itemPoseSheet.form(handForm);
               itemPoseSheet.section = handsSection;
               if (!isArmless && !isSingleArm) {
                  editor.addSheetWithColor(
                        "Right Hand Visible",
                        hand.rightHandVisible,
                        Icons.VISIBLE,
                        UIReplaysEditor.getColor("visible"),
                        () -> hand.rightHandVisible.interpolate((float)editor.getReplayTick(), true)
                     )
                     .section = handsSection;
                  editor.addSheetWithColor(
                        "Left Hand Visible",
                        hand.leftHandVisible,
                        Icons.VISIBLE,
                        UIReplaysEditor.getColor("visible"),
                        () -> hand.leftHandVisible.interpolate((float)editor.getReplayTick(), false)
                     )
                     .section = handsSection;
                  editor.addSheetWithColor(
                        "World Interaction",
                        hand.worldInteraction,
                        Icons.BLOCK,
                        UIReplaysEditor.getColor("world_interaction"),
                        () -> hand.worldInteraction.interpolate((float)editor.getReplayTick(), false)
                     )
                     .section = handsSection;
                  editor.addSheetWithColor(
                        "Replay Interaction",
                        hand.replayInteraction,
                        Icons.FILM,
                        UIReplaysEditor.getColor("replay_interaction"),
                        () -> hand.replayInteraction.interpolate((float)editor.getReplayTick(), false)
                     )
                     .section = handsSection;
               }

               editor.createSheet("Off Hand Item", replay.keyframes.offHand, Icons.BLOCK, color++, null, () -> ItemStack.EMPTY).section = handsSection;
               editor.createSheet("Show Particles", hand.showUseParticles, Icons.BUBBLE, color++, null, () -> true).section = motionSection;
               editor.addSheetWithColor(
                     "Right Swing",
                     hand.rightSwingProgress,
                     Icons.MAIN_HANDLE,
                     UIReplaysEditor.getColor("right_swing"),
                     () -> hand.rightSwingProgress.interpolate((float)editor.getReplayTick(), 0.0F)
                  )
                  .section = motionSection;
               editor.addSheetWithColor(
                     "Left Swing",
                     hand.leftSwingProgress,
                     Icons.LEFT_HANDLE,
                     UIReplaysEditor.getColor("left_swing"),
                     () -> hand.leftSwingProgress.interpolate((float)editor.getReplayTick(), 0.0F)
                  )
                  .section = motionSection;
               if (!isArmless && !isSingleArm) {
                  editor.createSheet("Left-handed Main Arm", hand.mainArm, Icons.LIMB, color++, null, () -> false).section = motionSection;
                  editor.addSheetWithColor(
                        "Right Hand Motion",
                        hand.rightTransform,
                        Icons.POSE,
                        UIReplaysEditor.getColor("right_hand_motion"),
                        () -> ((Transform)hand.rightTransform.interpolate((float)editor.getReplayTick(), new Transform())).copy()
                     )
                     .section = motionSection;
                  editor.addSheetWithColor(
                        "Left Hand Motion",
                        hand.leftTransform,
                        Icons.POSE,
                        UIReplaysEditor.getColor("left_hand_motion"),
                        () -> ((Transform)hand.leftTransform.interpolate((float)editor.getReplayTick(), new Transform())).copy()
                     )
                     .section = motionSection;
               }
            }
         }
      }
   }

   public boolean pick(UIPovEditor editor, UIContext context, Area viewport) {
      if (editor.isVisible() && editor.isHandSection() && editor.getReplay() != null) {
         if (editor.getReplay().keyframes instanceof ReplayKeyframesPovAccess access) {
            RecordedHandData hand = access.bbsPov$getHand();
            if (hand == null) {
               return false;
            } else {
               String itemBone = context.mouseButton == 0 && !hand.itemPose.isEmpty() ? PovHandPicking.pickItem(context, viewport) : null;
               if (itemBone != null) {
                  editor.selectClosestKeyframe(hand.itemPose);
                  if (editor.keyframeEditor.editor instanceof UIPoseKeyframeFactory poseFactory) {
                     poseFactory.poseEditor.selectBone(itemBone);
                  }

                  return true;
               } else {
                  String bone = context.mouseButton == 0 ? PovHandPicking.getPickedBone() : null;
                  if (bone == null) {
                     return false;
                  } else {
                     KeyframeChannel<Pose> activeOverlay = null;
                     int additional = (Integer)BBSSettings.recordingPoseOverlays.get();

                     for (int k = additional - 1; k >= 0; k--) {
                        KeyframeChannel<Pose> add = hand.poseTracks.get(TrackId.property("", "pose_overlay" + k));
                        if (add != null && !add.isEmpty()) {
                           activeOverlay = add;
                           break;
                        }
                     }

                     if (activeOverlay == null) {
                        KeyframeChannel<Pose> overlay = hand.poseTracks.get(TrackId.property("", "pose_overlay"));
                        if (overlay != null && !overlay.isEmpty()) {
                           activeOverlay = overlay;
                        }
                     }

                     KeyframeChannel<Pose> targetPoseChannel = activeOverlay != null ? activeOverlay : hand.pose;
                     if (targetPoseChannel.isEmpty()) {
                        UIKeyframeSheet poseSheet = editor.keyframeEditor.view.getGraph().getSheet("pose");
                        if (poseSheet != null) {
                           String selectedModel = this.currentModel(editor, hand);
                           boolean isMob = HandStateApplier.isEntityId(selectedModel) || this.baseForm(editor, hand) instanceof MobForm;
                           Pose defaultPose = isMob
                              ? (editor.getHandEditorMobForm().pose.get() != null ? ((Pose)editor.getHandEditorMobForm().pose.get()).copy() : new Pose())
                              : (editor.getHandEditorForm().pose.get() != null ? ((Pose)editor.getHandEditorForm().pose.get()).copy() : new Pose());
                           Keyframe<Pose> keyframe = editor.keyframeEditor.view.getGraph().addKeyframe(poseSheet, (float)editor.getReplayTick(), defaultPose);
                           editor.keyframeEditor.view.getGraph().selectKeyframe(keyframe);
                        }
                     } else {
                        editor.selectClosestKeyframe(targetPoseChannel);
                     }

                     if (editor.keyframeEditor.editor instanceof UIPoseKeyframeFactory poseFactory) {
                        if (poseFactory.poseEditor.hasBone(bone)) {
                           poseFactory.poseEditor.selectBone(bone);
                        } else {
                           boolean found = false;

                           for (String b : poseFactory.poseEditor.groups.list.getList()) {
                              if (b.equalsIgnoreCase(bone) || b.endsWith("/" + bone) || b.endsWith(bone) || bone.endsWith("/" + b) || bone.endsWith(b)) {
                                 poseFactory.poseEditor.selectBone(b);
                                 found = true;
                                 break;
                              }
                           }

                           if (!found) {
                              if (!bone.equals("right_arm") && !bone.contains("right_front") && !bone.contains("fp_main") && !bone.contains("main_hand")) {
                                 if (bone.equals("left_arm") || bone.contains("left_front") || bone.contains("fp_offhand") || bone.contains("off_hand")) {
                                    for (String alias : new String[]{
                                       "left_front_leg", "fp_offhand", "left_arm", "arms", "left_middle_front_leg", "leg8", "leg4", "front_left_leg"
                                    }) {
                                       if (poseFactory.poseEditor.hasBone(alias)) {
                                          poseFactory.poseEditor.selectBone(alias);
                                          found = true;
                                          break;
                                       }
                                    }
                                 }
                              } else {
                                 for (String aliasx : new String[]{
                                    "right_front_leg", "fp_main", "right_arm", "arms", "right_middle_front_leg", "leg7", "leg3", "front_right_leg"
                                 }) {
                                    if (poseFactory.poseEditor.hasBone(aliasx)) {
                                       poseFactory.poseEditor.selectBone(aliasx);
                                       found = true;
                                       break;
                                    }
                                 }
                              }
                           }

                           if (!found) {
                              poseFactory.poseEditor.selectBone(bone);
                           }
                        }
                     }

                     return true;
                  }
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void reloadModel(UIPovEditor editor) {
      if (editor.getReplay() != null && editor.getReplay().keyframes instanceof ReplayKeyframesPovAccess access) {
         RecordedHandData hand = access.bbsPov$getHand();
         if (hand != null) {
            String selectedModel = this.currentModel(editor, hand);
            label27:
            if (HandStateApplier.isEntityId(selectedModel)) {
               editor.getHandEditorMobForm().mobID.set(selectedModel);
               if (this.baseForm(editor, hand) instanceof MobForm baseMob && baseMob.pose.get() != null) {
                  editor.getHandEditorMobForm().pose.set(((Pose)baseMob.pose.get()).copy());
                  break label27;
               }

               editor.getHandEditorMobForm().pose.set(new Pose());
            } else {
               editor.getHandEditorForm().model.set(selectedModel);
               editor.getHandEditorForm().texture.set(this.currentTexture(editor, hand));
               ModelForm baseForm = this.baseModelForm(editor, hand);
               if (baseForm != null && baseForm.pose.get() != null) {
                  editor.getHandEditorForm().pose.set(((Pose)baseForm.pose.get()).copy());
               }
            }
         }
      }

      if (editor.isHandSection()) {
         editor.refreshSheets(false);
      }
   }

   public String currentModel(UIPovEditor editor, RecordedHandData hand) {
      boolean hasExplicitKeyframe;
      String model;
      hasExplicitKeyframe = hand != null && !hand.model.isEmpty();
      model = hasExplicitKeyframe ? (String)hand.model.interpolate((float)editor.getReplayTick(), null) : null;
      label79:
      if (model == null || model.isBlank() || !hasExplicitKeyframe && "player".equals(model)) {
         Form base = this.baseForm(editor, hand);
         if (base instanceof MobForm mobForm && mobForm.mobID.get() != null && !((String)mobForm.mobID.get()).isBlank()) {
            model = (String)mobForm.mobID.get();
            break label79;
         }

         if (base instanceof ModelForm baseForm && baseForm.model.get() != null && !((String)baseForm.model.get()).isBlank()) {
            model = (String)baseForm.model.get();
         }
      }

      if ((model == null || model.isBlank() || !hasExplicitKeyframe && "player".equals(model))
         && editor.getReplay() != null
         && editor.getReplay().form.get() != null) {
         Form root = FormUtils.getRoot((Form)editor.getReplay().form.get());
         if (root instanceof MobForm mob && mob.mobID.get() != null && !((String)mob.mobID.get()).isBlank()) {
            model = (String)mob.mobID.get();
            return model != null && !model.isBlank() ? model : "player/steve";
         }

         if (root instanceof ModelForm mf && mf.model.get() != null && !((String)mf.model.get()).isBlank()) {
            model = (String)mf.model.get();
         }
      }

      return model != null && !model.isBlank() ? model : "player/steve";
   }

   public Link currentTexture(UIPovEditor editor, RecordedHandData hand) {
      Link authored = (Link)hand.texture.interpolate((float)editor.getReplayTick(), null);
      if (authored != null) {
         return authored;
      } else {
         Form base = this.baseForm(editor, hand);
         String selectedModel = this.currentModel(editor, hand);
         if (base instanceof MobForm mobBase) {
            Link baseTexture = (Link)mobBase.texture.get();
            if (baseTexture != null) {
               return baseTexture;
            } else {
               Link own = BBSMobHandRenderer.defaultTexture(mobBase);
               return own != null ? own : RecordedHandData.DEFAULT_TEXTURE;
            }
         } else {
            label43: {
               if (base instanceof ModelForm baseForm && selectedModel.equals(baseForm.model.get())) {
                  Link baseTexture = (Link)baseForm.texture.get();
                  if (baseTexture != null) {
                     return baseTexture;
                  }
                  break label43;
               }

               if (base instanceof MobForm mobForm) {
                  Link baseTexture = (Link)mobForm.texture.get();
                  if (baseTexture != null) {
                     return baseTexture;
                  }
               }
            }

            editor.getHandEditorForm().model.set(this.currentModel(editor, hand));
            ModelInstance model = ModelFormRenderer.getModel(editor.getHandEditorForm());
            Link texture = model == null ? null : model.getTexture();
            return texture == null ? RecordedHandData.DEFAULT_TEXTURE : texture;
         }
      }
   }

   public Color currentColor(UIPovEditor editor, RecordedHandData hand) {
      if (hand != null && !hand.color.isEmpty()) {
         Color authored = (Color)hand.color.interpolate((float)editor.getReplayTick(), null);
         if (authored != null) {
            return authored.copy();
         }
      }

      if (this.baseForm(editor, hand) instanceof ModelForm baseForm && baseForm.color.get() != null) {
         return ((Color)baseForm.color.get()).copy();
      }

      return Color.white();
   }

   public Color currentColorOverlay(UIPovEditor editor, RecordedHandData hand) {
      if (hand != null && !hand.colorOverlay.isEmpty()) {
         Color authored = (Color)hand.colorOverlay.interpolate((float)editor.getReplayTick(), null);
         if (authored != null) {
            return authored.copy();
         }
      }

      Form base = this.baseForm(editor, hand);
      if (base instanceof ModelForm baseForm && baseForm.overlayColor.get() != null) {
         return ((Color)baseForm.overlayColor.get()).copy();
      }

      if (base instanceof MobForm mobForm && mobForm.overlayColor.get() != null) {
         return ((Color)mobForm.overlayColor.get()).copy();
      }

      return new Color(1.0F, 1.0F, 1.0F, 0.0F);
   }

   public Form baseForm(UIPovEditor editor, RecordedHandData hand) {
      if (hand != null && hand.baseForm.get() != null) {
         Form root = FormUtils.getRoot((Form)hand.baseForm.get());
         if (root instanceof ModelForm modelForm && modelForm.model.get() != null && !((String)modelForm.model.get()).isBlank()) {
            return modelForm;
         }

         if (root instanceof MobForm mobForm && mobForm.mobID.get() != null && !((String)mobForm.mobID.get()).isBlank()) {
            return mobForm;
         }

         if (root != null) {
            return root;
         }
      }

      return this.replayForm(editor);
   }

   public ModelForm baseModelForm(UIPovEditor editor, RecordedHandData hand) {
      return this.baseForm(editor, hand) instanceof ModelForm mf ? mf : null;
   }

   private Form replayForm(UIPovEditor editor) {
      Form form = null;
      if (editor.getReplay() != null) {
         form = (Form)editor.getReplay().form.get();
      }

      if (form == null) {
         IEntity entity = editor.getFilmPanel().getController().getCurrentEntity();
         form = entity == null ? null : entity.getForm();
      }

      Form root = form == null ? null : FormUtils.getRoot(form);
      if (root instanceof ModelForm modelForm && modelForm.model.get() != null && !((String)modelForm.model.get()).isBlank()) {
         return modelForm;
      }

      return (Form)(root instanceof MobForm ? (MobForm)root : root);
   }

   private ModelForm replayModelForm(UIPovEditor editor) {
      return this.replayForm(editor) instanceof ModelForm mf ? mf : null;
   }

   public UIKeyframeSheet createBoneSheet(UIPovEditor editor, String sheetId, String bone, KeyframeChannel<PoseTransform> channel, int colorIndex) {
      ModelForm handForm = editor.getHandEditorForm();
      int color = UIKeyframeEditor.COLORS[colorIndex % UIKeyframeEditor.COLORS.length];
      PoseTransform defaultBoneTransform = handForm.pose.get() != null && ((Pose)handForm.pose.get()).get(bone) != null
         ? copyPose(((Pose)handForm.pose.get()).get(bone))
         : new PoseTransform();
      ValueTransform property = new ValueTransform(sheetId, copyPose(defaultBoneTransform));
      UIKeyframeSheet sheet = new UIKeyframeSheet(sheetId, IKey.constant(bone), color, channel, property, true);
      sheet.icon(Icons.LIMB);
      sheet.form((Form)(this.baseForm(editor, this.currentHand(editor)) instanceof MobForm ? editor.getHandEditorMobForm() : handForm));
      sheet.seed(() -> copyPose((PoseTransform)channel.interpolate((float)editor.getReplayTick(), defaultBoneTransform)));
      editor.addPendingSheet(sheet);
      return sheet;
   }

   public boolean getWorldMatrix(UIPovEditor editor, Matrix4f output) {
      String selected = editor.getGizmoBone();
      Matrix4f matrix = selected == null ? null : PovHandMatrices.getFull(selected);
      if (matrix == null) {
         return false;
      } else {
         output.set(matrix);
         return true;
      }
   }

   private boolean hasPoseKeys(UIPovEditor editor, RecordedHandData hand, String bone) {
      KeyframeChannel<?> track = this.boneTrack(editor, hand, bone);
      if (hand.pose.isEmpty() && (track == null || track.isEmpty())) {
         for (KeyframeChannel<?> channel : hand.poseTracks.tracks.values()) {
            if (channel.getId().startsWith("pose_overlay") && !channel.isEmpty()) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   private KeyframeChannel<?> boneTrack(UIPovEditor editor, RecordedHandData hand, String bone) {
      HandBoneUtils.HandBones bones = this.baseForm(editor, hand) instanceof MobForm mobBase
         ? HandBoneUtils.collect(mobBase)
         : HandBoneUtils.collect(ModelFormRenderer.getModel(editor.getHandEditorForm()));
      if (bone.equals(bones.mainRoot())) {
         return hand.rightPose;
      } else {
         return bone.equals(bones.offRoot()) ? hand.leftPose : hand.poseTracks.get(TrackId.bone("", bone));
      }
   }

   private RecordedHandData currentHand(UIPovEditor editor) {
      return editor.getReplay() != null && editor.getReplay().keyframes instanceof ReplayKeyframesPovAccess access ? access.bbsPov$getHand() : null;
   }

   private static PoseTransform copyPose(PoseTransform pose) {
      PoseTransform copy = new PoseTransform();
      copy.copy(pose);
      return copy;
   }
}
