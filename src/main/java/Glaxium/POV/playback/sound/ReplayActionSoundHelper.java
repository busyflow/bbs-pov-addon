package Glaxium.POV.playback.sound;

import Glaxium.POV.actions.RecordedPovActions;
import Glaxium.POV.actions.clip.CameraShakePovActionClip;
import Glaxium.POV.actions.clip.MenuPovActionClip;
import Glaxium.POV.actions.clip.ScreenEffectPovActionClip;
import Glaxium.POV.actions.clip.ToastPovActionClip;
import Glaxium.POV.hand.RecordedHandData;
import Glaxium.POV.hud.RecordedHudData;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import mchorse.bbs_mod.actions.types.item.ItemActionClip;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.entities.EntityState;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.utils.clips.Clip;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Arm;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Vec3d;

public final class ReplayActionSoundHelper {
   private static final Random RANDOM = new Random();
   private static final Map<String, ReplayActionSoundHelper.ReplaySoundState> STATES = new HashMap<>();

   private ReplayActionSoundHelper() {
   }

   public static void clear() {
      for (ReplayActionSoundHelper.ReplaySoundState state : STATES.values()) {
         if (state.elytraSound != null) {
            state.elytraSound.stopSound();
            state.elytraSound = null;
         }
      }

      STATES.clear();
   }

   public static void tick(
      MinecraftClient client, Replay replay, IEntity entity, ReplayKeyframesPovAccess access, Vec3d origin, float replayTick, int cursorTick
   ) {
      if (client.world != null && origin != null) {
         String replayId = replay.getId();
         ReplayActionSoundHelper.ReplaySoundState state = STATES.computeIfAbsent(replayId, k -> new ReplayActionSoundHelper.ReplaySoundState());
         if (state.lastTick == Integer.MIN_VALUE || Math.abs(cursorTick - state.lastTick) > 2) {
            state.reset(cursorTick);
         } else if (cursorTick != state.lastTick) {
            int curTickInt = (int)Math.floor((double)replayTick);
            RecordedPovActions actions = access.bbsPov$getActions();
            if (actions != null) {
               for (Clip clip : actions.get()) {
                  if (clip instanceof ScreenEffectPovActionClip screenClip && screenClip.isActive(replayTick) && screenClip.hasEffect("totem")) {
                     float localTick = replayTick - (float)((Integer)screenClip.tick.get()).intValue();
                     int localTickInt = (int)Math.floor((double)localTick);
                     if (localTickInt >= 0 && localTickInt < (Integer)screenClip.duration.get()) {
                        boolean isTotemVisible = screenClip.totemVisible.isEmpty()
                           ? localTickInt == 0
                           : (Boolean)screenClip.totemVisible.interpolate(localTick, false);
                        boolean wasTotemVisible = localTickInt > 0 && !screenClip.totemVisible.isEmpty()
                           ? (Boolean)screenClip.totemVisible.interpolate(localTick - 1.0F, false)
                           : false;
                        float progress = screenClip.totemProgress.isEmpty() ? 0.0F : (Float)screenClip.totemProgress.interpolate(localTick, 0.0F);
                        boolean isPopStart = isTotemVisible && !wasTotemVisible
                           || isTotemVisible && localTickInt == 0 && state.lastTotemSoundTick < 0
                           || isTotemVisible && progress <= 0.05F && curTickInt - state.lastTotemSoundTick > 35;
                        if (isPopStart && curTickInt != state.lastTotemSoundTick) {
                           state.lastTotemSoundTick = curTickInt;
                           client.world.playSound(origin.x, origin.y + 1.0, origin.z, SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0F, 1.0F, false);
                        }
                     }
                     continue;
                  }

                  if (clip instanceof ScreenEffectPovActionClip screenClipx && screenClipx.isActive(replayTick) && screenClipx.hasEffect("spyglass")) {
                     int localTick = (int)Math.floor((double)(replayTick - (float)((Integer)screenClipx.tick.get()).intValue()));
                     if (localTick == 0 && state.lastSpyglassClip != screenClipx) {
                        state.lastSpyglassClip = screenClipx;
                        client.world.playSound(origin.x, origin.y + 1.5, origin.z, SoundEvents.ITEM_SPYGLASS_USE, SoundCategory.PLAYERS, 1.0F, 1.0F, false);
                     } else if (localTick >= (Integer)screenClipx.duration.get() - 1 && state.lastSpyglassClip == screenClipx) {
                        state.lastSpyglassClip = null;
                        client.world
                           .playSound(origin.x, origin.y + 1.5, origin.z, SoundEvents.ITEM_SPYGLASS_STOP_USING, SoundCategory.PLAYERS, 1.0F, 1.0F, false);
                     }
                     continue;
                  }

                  if (clip instanceof CameraShakePovActionClip shakeClip && shakeClip.isActive(replayTick)) {
                     int localTick = (int)Math.floor((double)(replayTick - (float)((Integer)shakeClip.tick.get()).intValue()));
                     if (localTick == 0 && state.lastHurtClip != shakeClip) {
                        state.lastHurtClip = shakeClip;
                        client.world
                           .playSound(
                              origin.x,
                              origin.y + 1.0,
                              origin.z,
                              SoundEvents.ENTITY_PLAYER_HURT,
                              SoundCategory.PLAYERS,
                              0.85F,
                              (float)(0.9F + RANDOM.nextDouble() * 0.2F),
                              false
                           );
                     }
                     continue;
                  }

                  if (clip instanceof MenuPovActionClip menuClip && menuClip.isActive(replayTick) && "death".equalsIgnoreCase(menuClip.resolveType())) {
                     int localTick = (int)Math.floor((double)(replayTick - (float)((Integer)menuClip.tick.get()).intValue()));
                     if (localTick == 0 && state.lastDeathClip != menuClip) {
                        state.lastDeathClip = menuClip;
                        client.world.playSound(origin.x, origin.y + 1.0, origin.z, SoundEvents.ENTITY_PLAYER_DEATH, SoundCategory.PLAYERS, 1.0F, 1.0F, false);
                     }
                     continue;
                  }

                  if (clip instanceof ToastPovActionClip toastClip && toastClip.isActive(replayTick)) {
                     int localTick = (int)Math.floor((double)(replayTick - (float)((Integer)toastClip.tick.get()).intValue()));
                     if (localTick == 0 && state.lastToastClip != toastClip) {
                        state.lastToastClip = toastClip;
                        boolean isChallenge = "challenge".equalsIgnoreCase((String)toastClip.frameType.get());
                        client.world
                           .playSound(
                              origin.x,
                              origin.y + 1.5,
                              origin.z,
                              isChallenge ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.UI_TOAST_IN,
                              SoundCategory.PLAYERS,
                              0.7F,
                              1.0F,
                              false
                           );
                     }
                  }
               }
            }

            RecordedHandData hand = access.bbsPov$getHand();
            float rightSwing = hand != null ? (Float)hand.rightSwingProgress.interpolate((float)curTickInt, 0.0F) : 0.0F;
            float leftSwing = hand != null ? (Float)hand.leftSwingProgress.interpolate((float)curTickInt, 0.0F) : 0.0F;
            ItemStack renderedMain = hand != null ? (ItemStack)hand.renderedMainHand.interpolate((float)curTickInt, ItemStack.EMPTY) : ItemStack.EMPTY;
            if (renderedMain.isEmpty() && replay != null && replay.keyframes != null && !replay.keyframes.hotbar.isEmpty()) {
               int sel = Math.max(0, Math.min(8, replay.keyframes.getSelectedSlot((float)curTickInt)));
               renderedMain = replay.keyframes.hotbar.interpolate((float)curTickInt, new mchorse.bbs_mod.film.replays.Hotbar()).get(sel);
            }

            ItemStack renderedOff = hand != null
               ? (ItemStack)hand.renderedOffHand.interpolate((float)curTickInt, ItemStack.EMPTY)
               : (
                  replay != null && replay.keyframes != null
                     ? (ItemStack)replay.keyframes.offHand.interpolate((float)curTickInt, ItemStack.EMPTY)
                     : ItemStack.EMPTY
               );
            if (!renderedMain.isOf(Items.FIREWORK_ROCKET) && !renderedOff.isOf(Items.FIREWORK_ROCKET)) {
               boolean var89 = false;
            } else {
               boolean var10000 = true;
            }

            if (hand != null) {
               int activeHand = (Integer)hand.activeHand.interpolate((float)curTickInt, 0);
               int useTime = (Integer)hand.useTime.interpolate((float)curTickInt, 0);
               ItemStack activeItem = (ItemStack)hand.activeItem.interpolate((float)curTickInt, ItemStack.EMPTY);
               if (activeHand != 0 && !activeItem.isEmpty() && !activeItem.isOf(Items.AIR)) {
                  UseAction action = activeItem.getUseAction();
                  if (action == UseAction.EAT) {
                     if (useTime > 0 && useTime % 4 == 0) {
                        client.world
                           .playSound(
                              origin.x,
                              origin.y + 1.5,
                              origin.z,
                              activeItem.getEatSound(),
                              SoundCategory.PLAYERS,
                              0.5F,
                              (float)(0.9F + RANDOM.nextDouble() * 0.2F),
                              false
                           );
                     }
                  } else if (action == UseAction.DRINK) {
                     if (useTime > 0 && useTime % 4 == 0) {
                        client.world
                           .playSound(
                              origin.x,
                              origin.y + 1.5,
                              origin.z,
                              activeItem.getDrinkSound(),
                              SoundCategory.PLAYERS,
                              0.5F,
                              (float)(0.9F + RANDOM.nextDouble() * 0.2F),
                              false
                           );
                     }
                  } else if (action != UseAction.BOW && action == UseAction.CROSSBOW) {
                     if (useTime == 1) {
                        client.world
                           .playSound(origin.x, origin.y + 1.5, origin.z, SoundEvents.ITEM_CROSSBOW_LOADING_START, SoundCategory.PLAYERS, 0.6F, 1.0F, false);
                     } else if (useTime == 10) {
                        client.world
                           .playSound(origin.x, origin.y + 1.5, origin.z, SoundEvents.ITEM_CROSSBOW_LOADING_MIDDLE, SoundCategory.PLAYERS, 0.6F, 1.0F, false);
                     } else if (useTime == 20) {
                        client.world
                           .playSound(origin.x, origin.y + 1.5, origin.z, SoundEvents.ITEM_CROSSBOW_LOADING_END, SoundCategory.PLAYERS, 0.6F, 1.0F, false);
                     }
                  }
               } else if (state.lastActiveHand != 0 && activeHand == 0 && !state.lastActiveItem.isEmpty()) {
                  UseAction lastAction = state.lastActiveItem.getUseAction();
                  if (lastAction == UseAction.EAT && state.lastActiveItem.isFood()) {
                     client.world
                        .playSound(
                           origin.x,
                           origin.y + 1.5,
                           origin.z,
                           SoundEvents.ENTITY_PLAYER_BURP,
                           SoundCategory.PLAYERS,
                           0.6F,
                           (float)(0.9F + RANDOM.nextDouble() * 0.2F),
                           false
                        );
                  } else if (lastAction == UseAction.BOW && state.lastUseTime > 3) {
                     client.world
                        .playSound(
                           origin.x,
                           origin.y + 1.5,
                           origin.z,
                           SoundEvents.ENTITY_ARROW_SHOOT,
                           SoundCategory.PLAYERS,
                           1.0F,
                           (float)(0.9F + RANDOM.nextDouble() * 0.2F),
                           false
                        );
                  } else if (lastAction == UseAction.SPEAR && state.lastUseTime > 5) {
                     client.world.playSound(origin.x, origin.y + 1.5, origin.z, SoundEvents.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 1.0F, 1.0F, false);
                  }
               }

               state.lastActiveHand = activeHand;
               state.lastUseTime = useTime;
               state.lastActiveItem = activeItem;
            }

            KeyframeChannel<Double> fallFlyingChannel = replay != null && replay.keyframes != null ? replay.keyframes.state(EntityState.GLIDING) : null;
            boolean isFallFlying = entity != null && entity.isFallFlying()
               || fallFlyingChannel != null && !fallFlyingChannel.isEmpty() && (Double)fallFlyingChannel.interpolate(replayTick, 0.0) >= 0.5;
            double speed = 0.0;
            if (!Double.isNaN(state.lastOriginX)) {
               double dx = origin.x - state.lastOriginX;
               double dy = origin.y - state.lastOriginY;
               double dz = origin.z - state.lastOriginZ;
               speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
            } else if (replay != null && replay.keyframes != null && !replay.keyframes.vX.isEmpty()) {
               double vx = (Double)replay.keyframes.vX.interpolate((float)curTickInt, 0.0);
               double vy = (Double)replay.keyframes.vY.interpolate((float)curTickInt, 0.0);
               double vz = (Double)replay.keyframes.vZ.interpolate((float)curTickInt, 0.0);
               speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
            }

            state.lastOriginX = origin.x;
            state.lastOriginY = origin.y;
            state.lastOriginZ = origin.z;
            ItemStack curMain = !renderedMain.isEmpty() ? renderedMain : (entity != null ? entity.getEquipmentStack(EquipmentSlot.MAINHAND) : ItemStack.EMPTY);
            ItemStack curOff = !renderedOff.isEmpty() ? renderedOff : (entity != null ? entity.getEquipmentStack(EquipmentSlot.OFFHAND) : ItemStack.EMPTY);
            boolean var56 = curMain.isOf(Items.FIREWORK_ROCKET) || curOff.isOf(Items.FIREWORK_ROCKET);
            if (!var56 && replay != null && replay.keyframes != null) {
               var56 = replay.keyframes.getMainHandStack(replayTick).isOf(Items.FIREWORK_ROCKET)
                  || ((ItemStack)replay.keyframes.offHand.interpolate(replayTick, ItemStack.EMPTY)).isOf(Items.FIREWORK_ROCKET);
               if (!var56 && replay.keyframes.hotbar != null && !replay.keyframes.hotbar.isEmpty()) {
                  mchorse.bbs_mod.film.replays.Hotbar hb = replay.keyframes.hotbar.interpolate(replayTick, new mchorse.bbs_mod.film.replays.Hotbar());
                  for (int h = 0; h < 9; h++) {
                     if (hb.get(h).isOf(Items.FIREWORK_ROCKET)) {
                        var56 = true;
                        break;
                     }
                  }
               }
            }

            boolean fireworkAction = false;
            if (replay != null && replay.actions != null) {
               for (Clip clip : replay.actions.get()) {
                  if (clip instanceof ItemActionClip) {
                     ItemActionClip itemClip = (ItemActionClip)clip;
                     if (((ItemStack)itemClip.itemStack.get()).isOf(Items.FIREWORK_ROCKET)) {
                        int clipTick = (Integer)itemClip.tick.get();
                        if (clipTick == curTickInt || clipTick == cursorTick) {
                           fireworkAction = true;
                           break;
                        }
                     }
                  }
               }
            }

            boolean fireworkCountDecreased = false;
            if (curTickInt > 0) {
               ItemStack prevMain = hand != null && !hand.renderedMainHand.isEmpty()
                  ? (ItemStack)hand.renderedMainHand.interpolate((float)(curTickInt - 1), ItemStack.EMPTY)
                  : (replay != null && replay.keyframes != null ? replay.keyframes.getMainHandStack((float)(curTickInt - 1)) : ItemStack.EMPTY);
               ItemStack prevOff = hand != null && !hand.renderedOffHand.isEmpty()
                  ? (ItemStack)hand.renderedOffHand.interpolate((float)(curTickInt - 1), ItemStack.EMPTY)
                  : (
                     replay != null && replay.keyframes != null
                        ? (ItemStack)replay.keyframes.offHand.interpolate((float)(curTickInt - 1), ItemStack.EMPTY)
                        : ItemStack.EMPTY
                  );
               if (prevMain.isOf(Items.FIREWORK_ROCKET) && (!curMain.isOf(Items.FIREWORK_ROCKET) || curMain.getCount() < prevMain.getCount())) {
                  fireworkCountDecreased = true;
               }

               if (prevOff.isOf(Items.FIREWORK_ROCKET) && (!curOff.isOf(Items.FIREWORK_ROCKET) || curOff.getCount() < prevOff.getCount())) {
                  fireworkCountDecreased = true;
               }
            }

            float prevRightSwing = hand != null && curTickInt > 0
               ? (Float)hand.rightSwingProgress.interpolate((float)(curTickInt - 1), 0.0F)
               : state.lastRightSwing;
            float prevLeftSwing = hand != null && curTickInt > 0
               ? (Float)hand.leftSwingProgress.interpolate((float)(curTickInt - 1), 0.0F)
               : state.lastLeftSwing;
            boolean fireworkSwing = var56 && (rightSwing > 0.05F && prevRightSwing <= 0.05F || leftSwing > 0.05F && prevLeftSwing <= 0.05F);
            boolean fireworkElytraBoost = var56 && isFallFlying && speed - state.lastSpeed >= 0.02;
            int activeHand = hand != null ? (Integer)hand.activeHand.interpolate((float)curTickInt, 0) : 0;
            int useTime = hand != null ? (Integer)hand.useTime.interpolate((float)curTickInt, 0) : 0;
            ItemStack activeItem = hand != null ? (ItemStack)hand.activeItem.interpolate((float)curTickInt, ItemStack.EMPTY) : ItemStack.EMPTY;
            boolean fireworkUseTime = activeHand != 0 && activeItem.isOf(Items.FIREWORK_ROCKET) && useTime >= 1;
            if (isFallFlying
               && (fireworkAction || fireworkCountDecreased || fireworkSwing || fireworkElytraBoost || fireworkUseTime)
               && (state.lastFireworkLaunchTick < 0 || curTickInt - state.lastFireworkLaunchTick > 15)) {
               state.lastFireworkLaunchTick = curTickInt;
               state.fireworkBoostTicks = 30;
               float yaw = entity != null
                  ? entity.getYaw()
                  : (replay != null && replay.keyframes != null ? (float)((Double)replay.keyframes.yaw.interpolate(replayTick, 0.0)).doubleValue() : 0.0F);
               float pitch = entity != null
                  ? entity.getPitch()
                  : (replay != null && replay.keyframes != null ? (float)((Double)replay.keyframes.pitch.interpolate(replayTick, 0.0)).doubleValue() : 0.0F);
               float radPitch = -pitch * (float) (Math.PI / 180.0);
               float radYaw = -yaw * (float) (Math.PI / 180.0);
               boolean isRightHanded = client != null && client.options != null && client.options.getMainArm() != null
                  ? client.options.getMainArm().getValue() == Arm.RIGHT
                  : true;
               boolean offHandHasFirework = curOff.isOf(Items.FIREWORK_ROCKET);
               boolean mainHandHasFirework = curMain.isOf(Items.FIREWORK_ROCKET);
               boolean isOffHandLaunch = offHandHasFirework && !mainHandHasFirework
                  || hand != null && (Integer)hand.activeHand.interpolate((float)curTickInt, 0) == 2
                  || leftSwing > 0.05F && rightSwing <= 0.05F;
               boolean isLeftArm = isRightHanded ? isOffHandLaunch : !isOffHandLaunch;
               double armOffsetX = isLeftArm ? 0.52 : -0.52;
               double armOffsetY = isFallFlying ? 0.08 : -0.2;
               double armOffsetZ = isFallFlying ? -0.25 : 0.25;
               Vec3d handOffset = new Vec3d(armOffsetX, armOffsetY, armOffsetZ).rotateX(radPitch).rotateY(radYaw);
               Vec3d soundPos = origin.add(0.0, 0.9, 0.0).add(handOffset);
               client.world.playSound(soundPos.x, soundPos.y, soundPos.z, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.PLAYERS, 1.0F, 1.0F, false);
            }

            if (!isFallFlying) {
               state.fireworkBoostTicks = 0;
            } else if (state.fireworkBoostTicks > 0) {
               state.fireworkBoostTicks--;
            }

            state.lastMainItem = curMain.getItem();
            state.lastMainCount = curMain.getCount();
            state.lastOffItem = curOff.getItem();
            state.lastOffCount = curOff.getCount();
            state.lastRightSwing = rightSwing;
            state.lastLeftSwing = leftSwing;
            if (isFallFlying) {
               if (state.elytraSound != null && !state.elytraSound.isDone()) {
                  state.elytraSound.update(origin, speed);
               } else {
                  state.elytraSound = new ReplayElytraSoundInstance(origin);
                  state.elytraSound.update(origin, speed);
                  client.getSoundManager().play(state.elytraSound);
               }
            } else if (state.elytraSound != null) {
               state.elytraSound.stopSound();
               state.elytraSound = null;
            }

            state.wasFallFlying = isFallFlying;
            state.lastSpeed = speed;
            RecordedHudData hud = access.bbsPov$getHud();
            if (hud != null) {
               int xpLevel = (Integer)hud.experienceLevel.interpolate((float)curTickInt, 0);
               double xpProgress = (Double)hud.experience.interpolate((float)curTickInt, 0.0);
               if (state.initializedHud) {
                  if (xpLevel > state.lastXpLevel) {
                     client.world.playSound(origin.x, origin.y + 1.5, origin.z, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.75F, 1.0F, false);
                  } else if (xpProgress > state.lastXpProgress + 0.01) {
                     client.world
                        .playSound(
                           origin.x,
                           origin.y + 1.5,
                           origin.z,
                           SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                           SoundCategory.PLAYERS,
                           0.4F,
                           (float)(0.8F + xpProgress * 0.4F),
                           false
                        );
                  }
               }

               state.lastXpLevel = xpLevel;
               state.lastXpProgress = xpProgress;
               state.initializedHud = true;
            }

            state.lastTick = cursorTick;
         }
      }
   }

   private static final class ReplaySoundState {
      int lastTick = Integer.MIN_VALUE;
      int lastTotemSoundTick = Integer.MIN_VALUE;
      Clip lastSpyglassClip;
      Clip lastHurtClip;
      Clip lastDeathClip;
      Clip lastToastClip;
      int lastActiveHand = 0;
      int lastUseTime = 0;
      ItemStack lastActiveItem = ItemStack.EMPTY;
      float lastRightSwing = 0.0F;
      float lastLeftSwing = 0.0F;
      int lastFireworkLaunchTick = -1000;
      int fireworkBoostTicks = 0;
      boolean wasFallFlying = false;
      int lastElytraSoundTick = Integer.MIN_VALUE;
      double lastSpeed = 0.0;
      ReplayElytraSoundInstance elytraSound;
      Item lastMainItem = Items.AIR;
      int lastMainCount = 0;
      Item lastOffItem = Items.AIR;
      int lastOffCount = 0;
      double lastOriginX = Double.NaN;
      double lastOriginY = Double.NaN;
      double lastOriginZ = Double.NaN;
      boolean initializedHud = false;
      int lastXpLevel = 0;
      double lastXpProgress = 0.0;

      void reset(int tick) {
         this.lastTick = tick;
         this.lastTotemSoundTick = Integer.MIN_VALUE;
         this.lastSpyglassClip = null;
         this.lastHurtClip = null;
         this.lastDeathClip = null;
         this.lastToastClip = null;
         this.lastActiveHand = 0;
         this.lastUseTime = 0;
         this.lastActiveItem = ItemStack.EMPTY;
         this.lastRightSwing = 0.0F;
         this.lastLeftSwing = 0.0F;
         this.lastFireworkLaunchTick = -1000;
         this.fireworkBoostTicks = 0;
         this.wasFallFlying = false;
         this.lastElytraSoundTick = Integer.MIN_VALUE;
         this.lastSpeed = 0.0;
         this.lastOriginX = Double.NaN;
         this.lastOriginY = Double.NaN;
         this.lastOriginZ = Double.NaN;
         this.initializedHud = false;
         this.lastXpLevel = 0;
         this.lastXpProgress = 0.0;
         if (this.elytraSound != null) {
            this.elytraSound.stopSound();
            this.elytraSound = null;
         }

         this.lastMainItem = Items.AIR;
         this.lastMainCount = 0;
         this.lastOffItem = Items.AIR;
         this.lastOffCount = 0;
      }
   }
}
