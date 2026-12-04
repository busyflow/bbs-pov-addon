package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.actions.bossbar.editor.UIBossBarLookKeyframeFactory;
import Glaxium.POV.actions.chat.editor.UIChatTextKeyframeFactory;
import Glaxium.POV.actions.chat.editor.UIExecutedTextKeyframeFactory;
import Glaxium.POV.actions.clip.GuiPovActionClip;
import Glaxium.POV.actions.gui.GuiSlotSchema;
import Glaxium.POV.actions.gui.editor.UIGuiSlotKeyframeFactory;
import Glaxium.POV.hud.RecordedHudData;
import Glaxium.POV.hud.editor.UIConstrainedNumericKeyframeFactory;
import Glaxium.POV.hud.editor.UIHotbarItemKeyframeFactory;
import Glaxium.POV.hud.editor.UIHotbarTransformKeyframeFactory;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import Glaxium.POV.integration.access.bbs.UIFilmPanelPovAccess;
import Glaxium.POV.replay.PovReplaySettings;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIKeyframeFactory;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {UIKeyframeFactory.class},
   remap = false
)
public abstract class UIKeyframeFactoryPovMixin {
   @Inject(
      method = {"createPanel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void bbsPov$createLayoutPanel(UITrackValue track, UIKeyframes editor, CallbackInfoReturnable<UIKeyframeFactory> info) {
      if (track == null) {
         return;
      }

      UIKeyframeSheet sheet = track.sheet;
      Keyframe keyframe = track.getKeyframe();

      if (sheet == null && keyframe != null && editor != null && editor.getDopeSheet() != null) {
         for (UIKeyframeSheet s : editor.getDopeSheet().getSheets()) {
            if (s.channel == keyframe.getParent() || s.channel != null && s.channel.getKeyframes().contains(keyframe)) {
               sheet = s;
               break;
            }
         }
      }

      if (sheet == null && keyframe != null && editor != null && editor.getGraph() != null) {
         for (UIKeyframeSheet sx : editor.getGraph().getSheets()) {
            if (sx.channel == keyframe.getParent() || sx.channel != null && sx.channel.getKeyframes().contains(keyframe)) {
               sheet = sx;
               break;
            }
         }
      }

      String id = null;
      if (sheet != null && sheet.id != null) {
         id = sheet.id;
      } else if (keyframe != null && keyframe.getParent() != null) {
         id = keyframe.getParent().getId();
      } else if (sheet != null && sheet.channel != null) {
         id = sheet.channel.getId();
      }

      Replay replay;
      UIFilmPanel filmPanel;
      label330: {
         filmPanel = PovReplaySettings.getFilmPanel();
         replay = null;
         if (filmPanel instanceof UIFilmPanelPovAccess access && access.bbsPov$getEditor() != null) {
            replay = access.bbsPov$getEditor().getReplay();
            break label330;
         }

         if (filmPanel != null && filmPanel.replayEditor != null) {
            replay = filmPanel.replayEditor.getReplay();
         }
      }

      RecordedHudData hud = null;
      if (replay != null && replay.keyframes instanceof ReplayKeyframesPovAccess access) {
         hud = access.bbsPov$getHud();
      }

      Object val = track.getValue();

      if (val instanceof Transform) {
         boolean isLayout = id != null && (id.contains("layout") || id.contains("cursor") || id.contains("crosshair"))
            || sheet != null
               && sheet.title != null
               && sheet.title.get() != null
               && (
                  sheet.title.get().toLowerCase().contains("layout")
                     || sheet.title.get().equalsIgnoreCase("crosshair")
                     || sheet.title.get().equalsIgnoreCase("slots")
                     || sheet.title.get().equalsIgnoreCase("hearts")
                     || sheet.title.get().equalsIgnoreCase("food")
                     || sheet.title.get().equalsIgnoreCase("xp bar")
               );
         if (isLayout) {
            info.setReturnValue(new UIHotbarTransformKeyframeFactory(track, editor, hud, id));
            return;
         }
      }

      if (val instanceof ItemStack) {
         info.setReturnValue(new UIHotbarItemKeyframeFactory(track, editor));
      } else {
         if (val instanceof String) {
            if ("bossbar_color".equals(id) || "color".equals(id)) {
               info.setReturnValue(new UIBossBarLookKeyframeFactory(track, editor, UIBossBarLookKeyframeFactory.Mode.COLOR));
               return;
            }

            if ("bossbar_style".equals(id) || "style".equals(id)) {
               info.setReturnValue(new UIBossBarLookKeyframeFactory(track, editor, UIBossBarLookKeyframeFactory.Mode.STYLE));
               return;
            }

            if ("executed_text".equals(id) || "execution_text".equals(id)) {
               info.setReturnValue(new UIExecutedTextKeyframeFactory(track, editor));
               return;
            }

            if ("chat_text".equals(id)) {
               info.setReturnValue(new UIChatTextKeyframeFactory(track, editor));
               return;
            }
         }

         if (id != null) {
            if ("crafting_grid".equals(id)
               || "inventory_slots".equals(id)
               || "hotbar_inventory_slots".equals(id)
               || "slots".equals(id)
               || "hotbar_slots".equals(id)
               || "slots_anchor".equals(id)
               || "hotbar_slots_anchor".equals(id)) {
               info.setReturnValue(new UIGuiSlotKeyframeFactory(track, editor));
            } else if ("gui_slots".equals(id)) {
               if (filmPanel == null) {
                  filmPanel = PovReplaySettings.getFilmPanel();
               }

               GuiPovActionClip guiClip = null;
               if (keyframe != null && keyframe.getParent() != null && keyframe.getParent().getParent() instanceof GuiPovActionClip clip) {
                  guiClip = clip;
               } else if (sheet != null && sheet.channel != null && sheet.channel.getParent() instanceof GuiPovActionClip clip) {
                  guiClip = clip;
               } else if (filmPanel != null && filmPanel.cameraEditor != null && filmPanel.cameraEditor.getClip() instanceof GuiPovActionClip clip) {
                  guiClip = clip;
               }

               if (guiClip != null) {
                  String guiId = guiClip.state.isEmpty() ? "inventory" : (String)guiClip.state.get(0).getValue();
                  GuiSlotSchema schema = GuiSlotSchema.get(guiId);
                  if (schema.getGroupedSlots().size() > 9) {
                     info.setReturnValue(null);
                     return;
                  }
               }

               info.setReturnValue(new UIGuiSlotKeyframeFactory(track, editor));
            } else {
               if ("gui_opacity".equals(id) || "bg_opacity".equals(id)) {
                  info.setReturnValue(floatPanel(track, editor, 0.0F, 1.0F));
               } else if ("selected_slot".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 8));
               } else if ("pov_hud_perspective".equals(id) || "perspective".equals(id) || "hotbar_perspective".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 2));
               } else if ("hotbar_health".equals(id) || "health".equals(id) || "previous_health".equals(id) || "health_container".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 1024));
               } else if ("hotbar_absorption".equals(id) || "absorption".equals(id) || "absorption_container".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 1024));
               } else if ("hotbar_hunger".equals(id) || "hunger".equals(id) || "hunger_container".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 20));
               } else if ("hotbar_mount_health".equals(id) || "mount_health".equals(id) || "mount_health_container".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 1024));
               } else if ("hotbar_heart_type".equals(id) || "heart_type".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 4));
               } else if ("hotbar_armor".equals(id) || "armor".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 20));
               } else if ("hotbar_air".equals(id) || "air".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 300));
               } else if ("hotbar_experience_level".equals(id) || "experience_level".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 9999));
               } else if ("pov_hand_active_hand".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 2));
               } else if ("book_page".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 99));
               } else if ("horse_variant".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 34));
               } else if ("beacon_primary".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 5));
               } else if ("beacon_level".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 4));
               } else if ("beacon_secondary".equals(id)) {
                  info.setReturnValue(integerPanel(track, editor, 0, 2));
               } else if (!"pov_hand_right_swing_progress".equals(id)
                  && !"right_swing_progress".equals(id)
                  && !"pov_hand_left_swing_progress".equals(id)
                  && !"left_swing_progress".equals(id)
                  && !"pov_hand_main_equip".equals(id)
                  && !"pov_hand_off_equip".equals(id)) {
                  if (!"bossbar_color".equals(id) && (!"color".equals(id) || !(val instanceof String))) {
                     if ("bossbar_style".equals(id) || "style".equals(id) && val instanceof String) {
                        info.setReturnValue(new UIBossBarLookKeyframeFactory(track, editor, UIBossBarLookKeyframeFactory.Mode.STYLE));
                     }
                  } else {
                     info.setReturnValue(new UIBossBarLookKeyframeFactory(track, editor, UIBossBarLookKeyframeFactory.Mode.COLOR));
                  }
               } else {
                  info.setReturnValue(floatPanel(track, editor, 0.0F, 1.0F));
               }
            }
         }
      }
   }

   private static UIKeyframeFactory<Integer> integerPanel(UITrackValue track, UIKeyframes editor, int minimum, int maximum) {
      return new UIConstrainedNumericKeyframeFactory<>(track, editor, (double)minimum, (double)maximum, true, value -> (int)Math.round(value));
   }

   private static UIKeyframeFactory<Double> doublePanel(UITrackValue track, UIKeyframes editor, double minimum, double maximum) {
      return new UIConstrainedNumericKeyframeFactory<>(track, editor, minimum, maximum, false, value -> value);
   }

   private static UIKeyframeFactory<Float> floatPanel(UITrackValue track, UIKeyframes editor, float minimum, float maximum) {
      return new UIConstrainedNumericKeyframeFactory<>(track, editor, (double)minimum, (double)maximum, false, value -> (float)value);
   }
}
