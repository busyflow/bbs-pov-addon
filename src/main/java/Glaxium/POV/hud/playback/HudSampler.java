package Glaxium.POV.hud.playback;

import Glaxium.POV.hud.HudState;
import Glaxium.POV.hud.RecordedHudData;
import mchorse.bbs_mod.film.replays.ReplayKeyframes;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.item.ItemStack;

public final class HudSampler {
   private static final float MAX_HEALTH_CONTAINER = 1200.0F;
   private static final int ABSORPTION_FLASH_WINDOW_TICKS = 10;
   private static final int HEALTH_STABLE_TICKS = 20;

   private HudSampler() {
   }

   public static HudState sample(RecordedHudData data, ReplayKeyframes replay, float tick) {
      if (data == null) {
         return null;
      } else {
         HudState state = new HudState();
         state.visible = (Boolean)data.visible.interpolate(tick, true);
         state.statusBarsVisible = (Boolean)data.statusBarsVisible.interpolate(tick, true);
         state.slotsVisible = (Boolean)data.slotsVisible.interpolate(tick, true);
         state.heartsVisible = (Boolean)data.heartsVisible.interpolate(tick, true);
         state.foodVisible = (Boolean)data.foodVisible.interpolate(tick, true);
         state.expVisible = (Boolean)data.expVisible.interpolate(tick, true);
         state.crosshair = (Boolean)data.crosshair.interpolate(tick, true);
         state.selectedSlot = replay.selectedSlot.isEmpty() ? 0 : clamp(replay.getSelectedSlot(tick), 0, 8);
         boolean hasSlots = !data.slotsAnchor.isEmpty();

         mchorse.bbs_mod.film.replays.Hotbar sampledHotbar = hasSlots ? replay.hotbar.interpolate(tick, new mchorse.bbs_mod.film.replays.Hotbar()) : null;
         for (int i = 0; i < 9; i++) {
            state.items[i] = sampledHotbar != null ? copyItem(sampledHotbar.get(i)) : ItemStack.EMPTY;
         }

         state.offhandItem = copyItem((ItemStack)replay.offHand.interpolate(tick, ItemStack.EMPTY));
         state.healthContainer = clamp((float)((Integer)data.healthContainer.interpolate(tick, 20)).intValue(), 0.0F, Float.MAX_VALUE);
         state.health = clamp((float)((Integer)data.health.interpolate(tick, 20)).intValue(), 0.0F, state.healthContainer);
         state.lastHealth = sampleHealth(data, tick - 1.0F, state.health);
         float[] recentHealth = recentRange(data.health, data.healthContainer, tick, state.health, 20);
         state.recentHealthLow = recentHealth[0];
         state.recentHealthHigh = recentHealth[1];
         state.previousHealth = data.previousHealth.isEmpty()
            ? clamp(state.recentHealthHigh, 0.0F, state.healthContainer)
            : clamp((float)((Integer)data.previousHealth.interpolate(tick, Math.round(state.recentHealthHigh))).intValue(), 0.0F, state.healthContainer);
         state.absorptionContainer = clamp((float)((Integer)data.absorptionContainer.interpolate(tick, 0)).intValue(), 0.0F, Float.MAX_VALUE);
         state.absorption = clamp((float)((Integer)data.absorption.interpolate(tick, 0)).intValue(), 0.0F, state.absorptionContainer);
         float[] recentAbsorption = recentRange(data.absorption, data.absorptionContainer, tick, state.absorption, 10);
         state.recentAbsorptionLow = recentAbsorption[0];
         state.recentAbsorptionHigh = recentAbsorption[1];
         state.heartType = clamp((Integer)data.heartType.interpolate(tick, 0), 0, 4);
         state.hardcore = (Boolean)data.hardcore.interpolate(tick, false);
         state.heartRegeneration = (Boolean)data.regeneration.interpolate(tick, false);
         state.armor = Math.max(0.0F, (float)((Integer)data.armor.interpolate(tick, 0)).intValue());
         state.hungerContainer = clamp((float)((Integer)data.hungerContainer.interpolate(tick, 20)).intValue(), 0.0F, Float.MAX_VALUE);
         state.hunger = clamp(
            (float)((Integer)data.hunger.interpolate(tick, 20)).intValue(), 0.0F, state.hungerContainer <= 0.0F ? 20.0F : state.hungerContainer
         );
         state.hungerEffect = (Boolean)data.hungerEffect.interpolate(tick, false);
         state.mountHealthContainer = clamp((float)((Integer)data.mountHealthContainer.interpolate(tick, 0)).intValue(), 0.0F, Float.MAX_VALUE);
         state.mountHealth = state.mountHealthContainer <= 0.0F
            ? 0.0F
            : clamp((float)((Integer)data.mountHealth.interpolate(tick, 0)).intValue(), 0.0F, state.mountHealthContainer);
         state.air = clamp((float)((Integer)data.air.interpolate(tick, 300)).intValue(), 0.0F, 300.0F);
         state.experience = clamp(((Double)data.experience.interpolate(tick, 0.0)).floatValue(), 0.0F, 1.0F);
         state.experienceLevel = clamp((Integer)data.experienceLevel.interpolate(tick, 0), 0, 9999);
         state.heartFlash = (Boolean)data.heartFlash.interpolate(tick, false);
         state.absorptionFlash = (Boolean)data.absorptionFlash.interpolate(tick, false);
         state.healthFlashAge = state.heartFlash ? getTrueRunAge(data.heartFlash, tick) : 0.0F;
         Transform transform = (Transform)data.layout.interpolate(tick, new Transform());
         state.layout.copy(transform);
         state.slotsLayout.copy((Transform)data.slotsLayout.interpolate(tick, new Transform()));
         state.heartsLayout.copy((Transform)data.heartsLayout.interpolate(tick, new Transform()));
         state.foodLayout.copy((Transform)data.foodLayout.interpolate(tick, new Transform()));
         state.expLayout.copy((Transform)data.expLayout.interpolate(tick, new Transform()));
         state.crosshairLayout.copy((Transform)data.crosshairLayout.interpolate(tick, new Transform()));
         state.cursorVisible = (Boolean)data.cursorVisible.interpolate(tick, false);
         state.cursorLayout.copy((Transform)data.cursorLayout.interpolate(tick, new Transform()));
         state.cursorItem = copyItem((ItemStack)data.cursorItem.interpolate(tick, ItemStack.EMPTY));
         state.alpha = 1.0F;
         return state;
      }
   }

   private static float sampleHealth(RecordedHudData data, float tick, float fallback) {
      float container = clamp((float)((Integer)data.healthContainer.interpolate(tick, 20)).intValue(), 0.0F, Float.MAX_VALUE);
      return clamp((float)((Integer)data.health.interpolate(tick, Math.round(fallback))).intValue(), 0.0F, container);
   }

   private static float[] recentRange(KeyframeChannel<Integer> value, KeyframeChannel<Integer> container, float tick, float current, int windowTicks) {
      float low = current;
      float high = current;

      for (int i = 1; i <= windowTicks; i++) {
         float maximum = clamp((float)((Integer)container.interpolate(tick - (float)i, 0)).intValue(), 0.0F, Float.MAX_VALUE);
         float sampled = clamp((float)((Integer)value.interpolate(tick - (float)i, 0)).intValue(), 0.0F, maximum);
         low = Math.min(low, sampled);
         high = Math.max(high, sampled);
      }

      return new float[]{low, high};
   }

   private static float getTrueRunAge(KeyframeChannel<Boolean> channel, float tick) {
      boolean previous = false;
      float start = tick;

      for (Keyframe<Boolean> keyframe : channel.getKeyframes()) {
         if (keyframe.getTick() > tick) {
            break;
         }

         boolean value = Boolean.TRUE.equals(keyframe.getValue());
         if (value && !previous) {
            start = keyframe.getTick();
         }

         previous = value;
      }

      return previous ? Math.max(0.0F, tick - start) : 0.0F;
   }

   private static ItemStack copyItem(ItemStack stack) {
      return stack == null ? ItemStack.EMPTY : stack.copy();
   }

   private static int clamp(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }
}
