package Glaxium.POV.hand.recording;

import Glaxium.POV.config.PovSettings;
import Glaxium.POV.hand.RecordedHandData;
import Glaxium.POV.integration.access.minecraft.HeldItemRendererPovAccess;
import java.util.List;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;

public final class HandRecorder {
   private int lastRecordedTick = Integer.MIN_VALUE;
   private boolean suppressRejectedConsumeSwing;
   private int spyglassCooldown = 0;
   private Boolean lastShowParticles = null;
   private int lastShowParticlesTick = Integer.MIN_VALUE;
   private Boolean lastRightHandVisible = null;
   private int lastRightHandVisibleTick = Integer.MIN_VALUE;
   private Boolean lastLeftHandVisible = null;
   private int lastLeftHandVisibleTick = Integer.MIN_VALUE;

   public void reset() {
      this.lastRecordedTick = Integer.MIN_VALUE;
      this.suppressRejectedConsumeSwing = false;
      this.spyglassCooldown = 0;
      this.lastShowParticles = null;
      this.lastShowParticlesTick = Integer.MIN_VALUE;
      this.lastRightHandVisible = null;
      this.lastRightHandVisibleTick = Integer.MIN_VALUE;
      this.lastLeftHandVisible = null;
      this.lastLeftHandVisibleTick = Integer.MIN_VALUE;
   }

   public boolean hasRecorded() {
      return this.lastRecordedTick != Integer.MIN_VALUE;
   }

   public void record(RecordedHandData data, int tick, ClientPlayerEntity player, Form recordingForm) {
      MinecraftClient client = MinecraftClient.getInstance();
      boolean using = player.isUsingItem();
      boolean rejectedConsume = !using
         && client.options.useKey.isPressed()
         && (hasConsumeAction(player.getMainHandStack()) || hasConsumeAction(player.getOffHandStack()));
      if (using) {
         this.suppressRejectedConsumeSwing = false;
      } else if (rejectedConsume) {
         this.suppressRejectedConsumeSwing = true;
      } else if (!player.handSwinging) {
         this.suppressRejectedConsumeSwing = false;
      }

      boolean usingSpyglass = using && (player.getActiveItem().isOf(Items.SPYGLASS) || player.isUsingSpyglass());
      if (usingSpyglass) {
         this.spyglassCooldown = 4;
      } else if (this.spyglassCooldown > 0) {
         this.spyglassCooldown--;
      }

      float rawSwing = this.suppressRejectedConsumeSwing ? 0.0F : clamp(player.getHandSwingProgress(1.0F), 0.0F, 1.0F);
      boolean isOffHand = player.preferredHand == Hand.OFF_HAND;
      boolean isLeftArm = player.getMainArm() == Arm.LEFT && !isOffHand || player.getMainArm() == Arm.RIGHT && isOffHand;
      float rightSwing = 0.0F;
      float leftSwing = 0.0F;
      if (PovSettings.isBakeHandSwing()) {
         rightSwing = player.handSwinging && !isLeftArm ? rawSwing : 0.0F;
         leftSwing = player.handSwinging && isLeftArm ? rawSwing : 0.0F;
      }
      data.rightSwingProgress.insert((float)tick, rightSwing);
      data.leftSwingProgress.insert((float)tick, leftSwing);
      HeldItemRendererPovAccess held = (HeldItemRendererPovAccess)client.gameRenderer.firstPersonRenderer;
      boolean isRightHanded = player.getMainArm() == Arm.RIGHT;
      ItemStack renderedMain = held != null && !held.bbsPov$getMainHand().isEmpty() ? held.bbsPov$getMainHand() : player.getMainHandStack();
      ItemStack renderedOff = held != null && !held.bbsPov$getOffHand().isEmpty() ? held.bbsPov$getOffHand() : player.getOffHandStack();
      ItemStack rightRendered = isRightHanded ? renderedMain : renderedOff;
      ItemStack leftRendered = isRightHanded ? renderedOff : renderedMain;
      boolean isRightArmVisible = isArmActuallyVisible(player, Arm.RIGHT, renderedMain, renderedOff);
      boolean isLeftArmVisible = isArmActuallyVisible(player, Arm.LEFT, renderedMain, renderedOff);
      float mainEquip = held != null ? held.bbsPov$getEquipProgressMainHand() : 1.0F;
      float offEquip = held != null ? held.bbsPov$getEquipProgressOffHand() : 1.0F;
      boolean isThirdPerson = client.options != null && !client.options.getPerspective().isFirstPerson();
      if (isThirdPerson) {
         if (mainEquip < 1.0F && !renderedMain.isEmpty()) {
            mainEquip = 1.0F;
         }

         if (offEquip < 1.0F && !renderedOff.isEmpty()) {
            offEquip = 1.0F;
         }
      }

      if (usingSpyglass || this.spyglassCooldown > 0 && player.getMainHandStack().isOf(Items.SPYGLASS)) {
         mainEquip = 1.0F;
      }

      if (usingSpyglass || this.spyglassCooldown > 0 && player.getOffHandStack().isOf(Items.SPYGLASS)) {
         offEquip = 1.0F;
      }

      float rightEquip = isRightHanded ? mainEquip : offEquip;
      float leftEquip = isRightHanded ? offEquip : mainEquip;
      data.mainEquipProgress.insert((float)tick, mainEquip);
      data.offEquipProgress.insert((float)tick, offEquip);
      data.renderedMainHand.insert((float)tick, renderedMain.copy());
      data.renderedOffHand.insert((float)tick, renderedOff.copy());
      float rightHandSwapY = 0.0F;
      float rightItemSwapY = 0.0F;
      if (this.lastRightHandVisible == null || this.lastRightHandVisible != isRightArmVisible) {
         float insertTick = this.lastRightHandVisible != null && tick != 0 ? (float)(tick + 1) : 0.0F;
         data.rightHandVisible.insert(insertTick, isRightArmVisible);
         this.lastRightHandVisible = isRightArmVisible;
         this.lastRightHandVisibleTick = tick;
      }

      if (this.lastLeftHandVisible == null || this.lastLeftHandVisible != isLeftArmVisible) {
         float insertTick = this.lastLeftHandVisible != null && tick != 0 ? (float)(tick + 1) : 0.0F;
         data.leftHandVisible.insert(insertTick, isLeftArmVisible);
         this.lastLeftHandVisible = isLeftArmVisible;
         this.lastLeftHandVisibleTick = tick;
      }

      float leftHandSwapY = 0.0F;
      float leftItemSwapY = 0.0F;
      data.activeHand.insert((float)tick, using ? (player.getActiveHand() == Hand.OFF_HAND ? 2 : 1) : 0);
      data.activeItem.insert((float)tick, using ? player.getActiveItem().copy() : ItemStack.EMPTY);
      if (this.lastShowParticles == null || this.lastShowParticles != using) {
         if (this.lastShowParticles != null && tick - this.lastShowParticlesTick > 1) {
            data.showUseParticles.insert((float)(tick - 1), this.lastShowParticles);
         }

         data.showUseParticles.insert((float)tick, using);
         this.lastShowParticles = using;
         this.lastShowParticlesTick = tick;
      }

      data.useTime.insert((float)tick, Math.max(0, player.getItemUseTime()));
      data.bobPhase.insert((float)tick, player.horizontalSpeed);
      data.bobStrength.insert((float)tick, Math.max(0.0F, player.strideDistance));
      data.renderYaw.insert((float)tick, player.renderYaw);
      data.renderPitch.insert((float)tick, player.renderPitch);
      float pitchDiff = player.getPitch(1.0F) - player.renderPitch;
      float yawDiff = player.getYaw(1.0F) - player.renderYaw;
      boolean hasSway = Math.abs(pitchDiff) >= 0.05F || Math.abs(yawDiff) >= 0.05F;
      float swayRotX = hasSway ? pitchDiff * 0.1F : 0.0F;
      float swayRotY = hasSway ? yawDiff * 0.1F : 0.0F;
      float bobPhase = -player.horizontalSpeed;
      float bobStrength = Math.max(0.0F, player.strideDistance);
      boolean hasBob = bobStrength >= 0.001F;
      float bobX = 0.0F;
      float bobY = 0.0F;
      float bobRotZ = 0.0F;
      float bobRotX = 0.0F;
      if (hasBob) {
         float sin = MathHelper.sin(bobPhase * (float) Math.PI);
         float cos = MathHelper.cos(bobPhase * (float) Math.PI);
         bobX = sin * bobStrength * 0.5F;
         bobY = -Math.abs(cos * bobStrength);
         bobRotZ = sin * bobStrength * 3.0F;
         bobRotX = Math.abs(MathHelper.cos(bobPhase * (float) Math.PI - 0.2F) * bobStrength) * 5.0F;
      }

      Transform rightTransform = new Transform();
      rightTransform.translate.set(bobX, bobY + rightHandSwapY, 0.0F);
      rightTransform.rotate
         .set((float)Math.toRadians((double)(swayRotX + bobRotX)), (float)Math.toRadians((double)swayRotY), (float)Math.toRadians((double)bobRotZ));
      rightTransform.scale.set(1.0F, 1.0F, 1.0F);
      Transform leftTransform = new Transform();
      leftTransform.translate.set(bobX, bobY + leftHandSwapY, 0.0F);
      leftTransform.rotate
         .set((float)Math.toRadians((double)(swayRotX + bobRotX)), (float)Math.toRadians((double)swayRotY), (float)Math.toRadians((double)bobRotZ));
      leftTransform.scale.set(1.0F, 1.0F, 1.0F);
      Transform rightItemTransform = new Transform();
      rightItemTransform.translate.set(bobX, bobY + rightItemSwapY, 0.0F);
      rightItemTransform.rotate
         .set((float)Math.toRadians((double)(swayRotX + bobRotX)), (float)Math.toRadians((double)swayRotY), (float)Math.toRadians((double)bobRotZ));
      rightItemTransform.scale.set(1.0F, 1.0F, 1.0F);
      Transform leftItemTransform = new Transform();
      leftItemTransform.translate.set(bobX, bobY + leftItemSwapY, 0.0F);
      leftItemTransform.rotate
         .set((float)Math.toRadians((double)(swayRotX + bobRotX)), (float)Math.toRadians((double)swayRotY), (float)Math.toRadians((double)bobRotZ));
      leftItemTransform.scale.set(1.0F, 1.0F, 1.0F);
      LiveHandMatrixCapture.onStartTick();
      this.recordMotionChannel(data.rightTransform, tick, rightTransform);
      this.recordMotionChannel(data.leftTransform, tick, leftTransform);
      this.recordMotionChannel(data.rightItemTransform, tick, rightItemTransform);
      this.recordMotionChannel(data.leftItemTransform, tick, leftItemTransform);
      this.lastRecordedTick = tick;
   }

   private void recordMotionChannel(KeyframeChannel<Transform> channel, int tick, Transform transform) {
      boolean isDef = isDefault(transform);
      Keyframe<Transform> lastKey = null;
      List<? extends Keyframe<Transform>> keyframes = channel.getKeyframes();

      for (int i = keyframes.size() - 1; i >= 0; i--) {
         Keyframe<Transform> kf = (Keyframe<Transform>)keyframes.get(i);
         if (kf.getTick() <= (float)tick) {
            lastKey = kf;
            break;
         }
      }

      if (lastKey == null) {
         if (!isDef) {
            if (tick > 1) {
               channel.insert(0.0F, new Transform());
            }

            if (tick > 0) {
               channel.insert((float)tick - 1.0F, new Transform());
            }

            channel.insert((float)tick, transform);
         }
      } else {
         Transform lastTransform = (Transform)lastKey.getValue();
         float lastTick = lastKey.getTick();
         boolean changed = !isNear(transform, lastTransform);
         if (changed) {
            if ((float)tick - lastTick > 1.0001F) {
               Transform hold = new Transform();
               hold.copy(lastTransform);
               channel.insert((float)tick - 1.0F, hold);
            }

            channel.insert((float)tick, transform);
         }
      }
   }

   private static boolean isNear(float a, float b) {
      return Math.abs(a - b) < 1.0E-4F;
   }

   private static boolean isNear(Transform a, Transform b) {
      if (a == b) {
         return true;
      } else {
         return a != null && b != null
            ? isNear(a.translate.x, b.translate.x)
               && isNear(a.translate.y, b.translate.y)
               && isNear(a.translate.z, b.translate.z)
               && isNear(a.rotate.x, b.rotate.x)
               && isNear(a.rotate.y, b.rotate.y)
               && isNear(a.rotate.z, b.rotate.z)
               && isNear(a.scale.x, b.scale.x)
               && isNear(a.scale.y, b.scale.y)
               && isNear(a.scale.z, b.scale.z)
            : false;
      }
   }

   private static boolean isDefault(Transform t) {
      return t == null
         ? true
         : isNear(t.translate.x, 0.0F)
            && isNear(t.translate.y, 0.0F)
            && isNear(t.translate.z, 0.0F)
            && isNear(t.rotate.x, 0.0F)
            && isNear(t.rotate.y, 0.0F)
            && isNear(t.rotate.z, 0.0F)
            && isNear(t.scale.x, 1.0F)
            && isNear(t.scale.y, 1.0F)
            && isNear(t.scale.z, 1.0F);
   }

   private static boolean hasConsumeAction(ItemStack stack) {
      UseAction action = stack.getUseAction();
      return action == UseAction.EAT || action == UseAction.DRINK;
   }

   public static boolean isArmActuallyVisible(ClientPlayerEntity player, Arm arm, ItemStack mainStack, ItemStack offStack) {
      if (LiveHandMatrixCapture.hasCapturedArm(arm)) {
         return true;
      } else {
         MinecraftClient client = MinecraftClient.getInstance();
         boolean isThirdPerson = client != null && client.options != null && !client.options.getPerspective().isFirstPerson();
         boolean isMainArm = player.getMainArm() == arm;
         ItemStack armStack = isMainArm ? mainStack : offStack;
         if (isThirdPerson && !armStack.isEmpty()) {
            return true;
         } else if (isMainArm && armStack.isEmpty()) {
            return true;
         } else {
            return mainStack.isOf(Items.FILLED_MAP) && offStack.isEmpty() ? true : armStack.isOf(Items.FILLED_MAP);
         }
      }
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }
}
