package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.editor.UIPovEditor;
import Glaxium.POV.editor.UIPovHandEditor;
import Glaxium.POV.hand.RecordedHandData;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import Glaxium.POV.integration.access.bbs.UIFilmPanelPovAccess;
import Glaxium.POV.integration.access.bbs.UIReplayPropertiesPovAccess;
import Glaxium.POV.replay.ReplayPovAccess;
import java.util.function.Consumer;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.UIKeys;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.film.replays.UIReplayPropertiesPanel;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.forms.UINestedEdit;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UISection;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.text.UITextbox;
import mchorse.bbs_mod.ui.utils.UI;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {UIReplayPropertiesPanel.class},
   remap = false
)
public abstract class UIReplayPropertiesPovMixin implements UIReplayPropertiesPovAccess {
   @Shadow
   @Final
   private UIFilmPanel filmPanel;
   @Shadow
   public UIElement properties;
   @Shadow
   public UITextbox nameTag;
   @Shadow
   private Replay replay;
   @Unique
   private UINestedEdit bbsPov$povPickEdit;
   @Unique
   private UIToggle bbsPov$povHardcoreLook;
   @Unique
   private UIToggle bbsPov$povCameraShake;
   @Unique
   private UIToggle bbsPov$povRealView;
   @Unique
   private UITrackpad bbsPov$povRealViewX;
   @Unique
   private UITrackpad bbsPov$povRealViewZ;

   @Shadow
   private void edit(Consumer<Replay> consumer) {
   }

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void bbsPov$init(UIFilmPanel filmPanel, CallbackInfo info) {
      this.bbsPov$povPickEdit = new UINestedEdit(edit -> {
         if (!edit) {
            this.bbsPov$pickBaseForm();
         } else {
            this.bbsPov$openHandEditor();
         }
      });
      if (this.bbsPov$povPickEdit.pick != null) {
         this.bbsPov$povPickEdit.pick.tooltip(UIKeys.SCENE_REPLAYS_CONTEXT_PICK_FORM);
      }

      if (this.bbsPov$povPickEdit.edit != null) {
         this.bbsPov$povPickEdit.edit.tooltip(UIKeys.SCENE_REPLAYS_CONTEXT_EDIT_FORM);
         this.bbsPov$povPickEdit.edit.setEnabled(true);
      }

      this.bbsPov$povHardcoreLook = new UIToggle(IKey.constant("Hardcore look"), toggle -> this.edit(r -> {
            if (r instanceof ReplayPovAccess access) {
               access.bbsPov$getHardcoreLook().set(toggle.getValue());
            }
         }));
      this.bbsPov$povHardcoreLook.tooltip(IKey.constant("Show that replay's actual head bone position in POV Camera mode"));
      this.bbsPov$povHardcoreLook.valueBinding(() -> {
         if (this.replay instanceof ReplayPovAccess access) {
            this.bbsPov$povHardcoreLook.setValue((Boolean)access.bbsPov$getHardcoreLook().get());
         }
      });
      this.bbsPov$povCameraShake = new UIToggle(IKey.constant("Camera shake"), toggle -> this.edit(r -> {
            if (r instanceof ReplayPovAccess access) {
               access.bbsPov$getCameraShake().set(toggle.getValue());
            }
         }));
      this.bbsPov$povCameraShake.tooltip(IKey.constant("Show baked Camera Shake for this replay in POV Camera mode"));
      this.bbsPov$povCameraShake.valueBinding(() -> {
         if (this.replay instanceof ReplayPovAccess access) {
            this.bbsPov$povCameraShake.setValue((Boolean)access.bbsPov$getCameraShake().get());
         }
      });
      this.bbsPov$povRealView = new UIToggle(IKey.constant("Real View"), toggle -> {
         this.edit(r -> {
            if (r instanceof ReplayPovAccess access) {
               access.bbsPov$getRealView().set(toggle.getValue());
            }
         });
         if (this.bbsPov$povRealViewX != null) {
            this.bbsPov$povRealViewX.setEnabled(toggle.getValue());
         }

         if (this.bbsPov$povRealViewZ != null) {
            this.bbsPov$povRealViewZ.setEnabled(toggle.getValue());
         }
      });
      this.bbsPov$povRealView.tooltip(IKey.constant("Show the replay actor body, arms, and legs in POV Camera mode while hiding the head"));
      this.bbsPov$povRealView.valueBinding(() -> {
         if (this.replay instanceof ReplayPovAccess access) {
            boolean enabled = (Boolean)access.bbsPov$getRealView().get();
            this.bbsPov$povRealView.setValue(enabled);
            if (this.bbsPov$povRealViewX != null) {
               this.bbsPov$povRealViewX.setEnabled(enabled);
            }

            if (this.bbsPov$povRealViewZ != null) {
               this.bbsPov$povRealViewZ.setEnabled(enabled);
            }
         }
      });
      this.bbsPov$povRealViewX = new UITrackpad(value -> this.edit(r -> {
            if (r instanceof ReplayPovAccess access) {
               access.bbsPov$getRealViewX().set(value.floatValue());
            }
         }));
      this.bbsPov$povRealViewX.tooltip(IKey.constant("Real View Camera X offset (strafe left/right)"));
      this.bbsPov$povRealViewX.valueBinding(() -> {
         if (this.replay instanceof ReplayPovAccess access) {
            this.bbsPov$povRealViewX.setValue((double)((Float)access.bbsPov$getRealViewX().get()).floatValue());
         }
      });
      this.bbsPov$povRealViewZ = new UITrackpad(value -> this.edit(r -> {
            if (r instanceof ReplayPovAccess access) {
               access.bbsPov$getRealViewZ().set(value.floatValue());
            }
         }));
      this.bbsPov$povRealViewZ.tooltip(IKey.constant("Real View Camera Z offset (forward/backward distance)"));
      this.bbsPov$povRealViewZ.valueBinding(() -> {
         if (this.replay instanceof ReplayPovAccess access) {
            this.bbsPov$povRealViewZ.setValue((double)((Float)access.bbsPov$getRealViewZ().get()).floatValue());
         }
      });
      UISection povSection = new UISection(IKey.constant("POV"));
      povSection.fields.add(this.bbsPov$povPickEdit);
      povSection.fields.add(this.bbsPov$povHardcoreLook);
      povSection.fields.add(this.bbsPov$povCameraShake);
      povSection.fields.add(this.bbsPov$povRealView);
      povSection.fields.add(UI.row(new UIElement[]{this.bbsPov$povRealViewX, this.bbsPov$povRealViewZ}));
      povSection.setExpanded(false);
      this.properties.addAfter(this.nameTag, povSection);
   }

   @Inject(
      method = {"setReplay"},
      at = {@At("TAIL")}
   )
   private void bbsPov$setReplay(Replay replay, CallbackInfo info) {
      if (this.bbsPov$povPickEdit != null) {
         if (replay != null && replay.keyframes instanceof ReplayKeyframesPovAccess access) {
            RecordedHandData hand = access.bbsPov$getHand();
            Form baseForm = hand != null && hand.baseForm.get() != null ? (Form)hand.baseForm.get() : (Form)replay.form.get();
            this.bbsPov$povPickEdit.setForm(baseForm);
         } else if (replay != null) {
            this.bbsPov$povPickEdit.setForm((Form)replay.form.get());
         } else {
            this.bbsPov$povPickEdit.setForm(null);
         }

         if (this.bbsPov$povPickEdit.edit != null) {
            this.bbsPov$povPickEdit.edit.setEnabled(true);
         }
      }

      if (this.bbsPov$povRealView != null) {
         boolean var10000;
         label45: {
            if (replay instanceof ReplayPovAccess access && (Boolean)access.bbsPov$getRealView().get()) {
               var10000 = true;
               break label45;
            }

            var10000 = false;
         }

         boolean realView = var10000;
         this.bbsPov$povRealView.setValue(realView);
         if (this.bbsPov$povRealViewX != null) {
            this.bbsPov$povRealViewX
               .setValue(replay instanceof ReplayPovAccess access ? (double)((Float)access.bbsPov$getRealViewX().get()).floatValue() : 0.0);
            this.bbsPov$povRealViewX.setEnabled(realView);
         }

         if (this.bbsPov$povRealViewZ != null) {
            this.bbsPov$povRealViewZ
               .setValue(replay instanceof ReplayPovAccess access ? (double)((Float)access.bbsPov$getRealViewZ().get()).floatValue() : 0.0);
            this.bbsPov$povRealViewZ.setEnabled(realView);
         }
      }
   }

   @Override
   public void bbsPov$setPovMode(boolean povActive) {
   }

   @Unique
   private void bbsPov$pickBaseForm() {
      Replay currentReplay = this.replay != null ? this.replay : (this.filmPanel.replayEditor != null ? this.filmPanel.replayEditor.getReplay() : null);
      if (currentReplay != null) {
         if (currentReplay.keyframes instanceof ReplayKeyframesPovAccess access) {
            RecordedHandData hand = access.bbsPov$getHand();
            if (hand != null) {
               Form current = (Form)hand.baseForm.get();
               if (current == null) {
                  current = (Form)currentReplay.form.get();
               }

               UIElement parent = this.filmPanel;
               if (this.filmPanel.getRoot() != null) {
                  parent = this.filmPanel.getParentContainer();
               }

               UIFormPalette palette = UIFormPalette.open(parent, false, current, picked -> {
                  Form copy = picked == null ? null : FormUtils.copy(picked);
                  hand.baseForm.set(copy);
                  if (this.bbsPov$povPickEdit != null) {
                     this.bbsPov$povPickEdit.setForm(copy);
                     if (this.bbsPov$povPickEdit.edit != null) {
                        this.bbsPov$povPickEdit.edit.setEnabled(true);
                     }
                  }

                  if (this.filmPanel instanceof UIFilmPanelPovAccess povAccess) {
                     UIPovEditor editor = povAccess.bbsPov$getEditor();
                     if (editor != null) {
                        editor.reloadHandModel();
                     }
                  }

                  if (this.filmPanel.replayEditor != null && this.filmPanel.replayEditor.replaysList != null) {
                     this.filmPanel.replayEditor.replaysList.replays.update();
                     mchorse.bbs_mod.film.replays.tracks.TimelineBodyPartSelection emptySel = new mchorse.bbs_mod.film.replays.tracks.TimelineBodyPartSelection();
                     emptySel.activePart = "";
                     this.filmPanel.replayEditor.replaysList.setBodyPartsReplay(currentReplay, emptySel);
                  }
               });
               if (palette != null) {
                  palette.updatable();
               }
            }
         }
      }
   }

   @Unique
   private void bbsPov$openHandEditor() {
      Replay currentReplay = this.replay != null ? this.replay : (this.filmPanel.replayEditor != null ? this.filmPanel.replayEditor.getReplay() : null);
      RecordedHandData hand = null;
      if (currentReplay != null && currentReplay.keyframes instanceof ReplayKeyframesPovAccess access) {
         hand = access.bbsPov$getHand();
      }

      UIPovHandEditor.open(this.filmPanel, currentReplay, hand);
   }
}
