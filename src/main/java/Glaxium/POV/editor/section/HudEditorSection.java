package Glaxium.POV.editor.section;

import Glaxium.POV.camera.clip.PovCameraClip;
import Glaxium.POV.editor.UIPovEditor;
import Glaxium.POV.hud.RecordedHudData;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet.Section;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.item.ItemStack;

public final class HudEditorSection implements PovEditorSection {
   public static final HudEditorSection INSTANCE = new HudEditorSection();

   private HudEditorSection() {
   }

   @Override
   public void fillSheets(UIPovEditor editor, boolean resetView) {
      Replay replay = editor.getReplay();
      if (replay != null && replay.keyframes instanceof ReplayKeyframesPovAccess access) {
         RecordedHudData hud = access.bbsPov$getHud();
         if (hud != null) {
            int color = 0;
            UIKeyframeSheet layoutSheet = editor.createSheet(
               "Layout",
               hud.layout,
               Icons.LAYOUT,
               color++,
               null,
               () -> ((Transform)hud.layout.interpolate((float)editor.getFilmPanel().getCursor(), new Transform())).copy()
            );
            UIKeyframeSheet slotsSheet = editor.createSheet(
               "Slots",
               hud.slotsLayout,
               Icons.HOTBAR,
               color++,
               null,
               () -> ((Transform)hud.slotsLayout.interpolate((float)editor.getFilmPanel().getCursor(), new Transform())).copy()
            );
            slotsSheet.setParent(layoutSheet);
            UIKeyframeSheet heartsSheet = editor.createSheet(
               "Hearts",
               hud.heartsLayout,
               Icons.HEART,
               color++,
               null,
               () -> ((Transform)hud.heartsLayout.interpolate((float)editor.getFilmPanel().getCursor(), new Transform())).copy()
            );
            heartsSheet.setParent(layoutSheet);
            UIKeyframeSheet foodSheet = editor.createSheet(
               "Food",
               hud.foodLayout,
               Icons.CROPS,
               color++,
               null,
               () -> ((Transform)hud.foodLayout.interpolate((float)editor.getFilmPanel().getCursor(), new Transform())).copy()
            );
            foodSheet.setParent(layoutSheet);
            UIKeyframeSheet expSheet = editor.createSheet(
               "XP Bar",
               hud.expLayout,
               Icons.SHARD,
               color++,
               null,
               () -> ((Transform)hud.expLayout.interpolate((float)editor.getFilmPanel().getCursor(), new Transform())).copy()
            );
            expSheet.setParent(layoutSheet);
            UIKeyframeSheet crosshairSheet = editor.createSheet(
               "Crosshair",
               hud.crosshairLayout,
               Icons.POINTER,
               color++,
               null,
               () -> ((Transform)hud.crosshairLayout.interpolate((float)editor.getFilmPanel().getCursor(), new Transform())).copy()
            );
            crosshairSheet.setParent(layoutSheet);
            color = editor.addSheet(
               "Status Bars", hud.statusBarsVisible, Icons.HEART, color, () -> hud.statusBarsVisible.interpolate((float)editor.getReplayTick(), true)
            );
            color = editor.addSheet("Visible", hud.visible, Icons.VISIBLE, color, () -> hud.visible.interpolate((float)editor.getReplayTick(), true));
            color = editor.addSheet("Zoom", hud.zoom, Icons.LOOKING, color, () -> hud.zoom.interpolate((float)editor.getReplayTick(), 1.0F));
            color = editor.addSheet(
               "Perspective", hud.perspective, Icons.CAMERA, color, () -> PovCameraClip.resolvePerspective(replay, (float)editor.getReplayTick())
            );
            Section cursorSection = new Section("pov_hud_section/cursor", IKey.constant("Cursor"), Icons.POINTER, 4243455);
            editor.createSheet(
                  "Cursor Layout",
                  hud.cursorLayout,
                  Icons.POINTER,
                  color++,
                  null,
                  () -> ((Transform)hud.cursorLayout.interpolate((float)editor.getFilmPanel().getCursor(), new Transform())).copy()
               )
               .section = cursorSection;
            editor.createSheet("Cursor Visible", hud.cursorVisible, Icons.LOOKING, color++, null, () -> false).section = cursorSection;
            editor.createSheet("Cursor Item", hud.cursorItem, Icons.BLOCK, color++, null, () -> ItemStack.EMPTY).section = cursorSection;
            Section equipmentSection = new Section("pov_hud_section/equipment", IKey.constant("Equipment"), Icons.HOTBAR, 16777011);
            editor.createSheet("Selected Slot", replay.keyframes.selectedSlot, Icons.POINTER, color++, null, () -> 0).section = equipmentSection;
            editor.createSheet("Slots", hud.slotsAnchor, Icons.HOTBAR, color++, null, () -> true).section = equipmentSection;
            editor.createSheet("Inventory Slots", hud.inventoryAnchor, Icons.KEY_CAP, color++, null, () -> true).section = equipmentSection;
            editor.createSheet("Offhand", replay.keyframes.offHand, Icons.LIMB, color++, null, () -> ItemStack.EMPTY).section = equipmentSection;
            Section healthSection = new Section("pov_hud_section/health", IKey.constant("Health"), Icons.HEART, 16728153);
            editor.createSheet("Health", hud.health, Icons.HEART, color++, null, () -> 20).section = healthSection;
            editor.createSheet("Previous Health", hud.previousHealth, Icons.HEART, color++, null, () -> 20).section = healthSection;
            editor.createSheet("Health Container", hud.healthContainer, Icons.HEART, color++, null, () -> 20).section = healthSection;
            editor.createSheet("Heart Type", hud.heartType, Icons.HEART, color++, null, () -> 0).section = healthSection;
            editor.createSheet("Hardcore", hud.hardcore, Icons.SKULL, color++, null, () -> false).section = healthSection;
            editor.createSheet("Regeneration", hud.regeneration, Icons.HEART, color++, null, () -> false).section = healthSection;
            editor.createSheet("Heart Flash", hud.heartFlash, Icons.HEART, color++, null, () -> false).section = healthSection;
            Section absorptionSection = new Section("pov_hud_section/absorption", IKey.constant("Absorption"), Icons.HEART, 16746530);
            editor.createSheet("Absorption", hud.absorption, Icons.HEART, color++, null, () -> 0).section = absorptionSection;
            editor.createSheet("Absorption Container", hud.absorptionContainer, Icons.HEART, color++, null, () -> 0).section = absorptionSection;
            editor.createSheet("Absorption Flash", hud.absorptionFlash, Icons.HEART, color++, null, () -> false).section = absorptionSection;
            Section hungerSection = new Section("pov_hud_section/hunger", IKey.constant("Hunger"), Icons.CROPS, 5888320);
            editor.createSheet("Hunger", hud.hunger, Icons.CROPS, color++, null, () -> 20).section = hungerSection;
            editor.createSheet("Hunger Container", hud.hungerContainer, Icons.CROPS, color++, null, () -> 20).section = hungerSection;
            editor.createSheet("Hunger Effect", hud.hungerEffect, Icons.CROPS, color++, null, () -> false).section = hungerSection;
            Section mountAirSection = new Section("pov_hud_section/mount_air", IKey.constant("Mount & Air"), Icons.BUBBLE, 4243455);
            editor.createSheet("Mount Health", hud.mountHealth, Icons.HEART, color++, null, () -> 0).section = mountAirSection;
            editor.createSheet("Mount Health Container", hud.mountHealthContainer, Icons.HEART, color++, null, () -> 0).section = mountAirSection;
            editor.createSheet("Air", hud.air, Icons.BUBBLE, color++, null, () -> 300).section = mountAirSection;
            Section armorXpSection = new Section("pov_hud_section/armor_xp", IKey.constant("Armor & XP"), Icons.ARMOR_CHESTPLATE, 4223999);
            editor.createSheet("Armor", hud.armor, Icons.ARMOR_CHESTPLATE, color++, null, () -> 0).section = armorXpSection;
            editor.createSheet("Experience", hud.experience, Icons.SHARD, color++, null, () -> 0.0).section = armorXpSection;
            editor.createSheet("Experience Level", hud.experienceLevel, Icons.SHARD, color, null, () -> 0).section = armorXpSection;
         }
      }
   }
}
