package Glaxium.POV.playback.sound;

import java.util.HashMap;
import java.util.Map;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.entities.EntityState;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class ReplayFootstepHelper {
   private static final Map<String, ReplayFootstepHelper.FootstepState> STATES = new HashMap<>();

   private ReplayFootstepHelper() {
   }

   public static void clear() {
      STATES.clear();
   }

   public static void tick(MinecraftClient client, Replay replay, IEntity entity, Vec3d origin, int cursorTick) {
      if (client.world != null && origin != null) {
         String replayId = replay.getId();
         ReplayFootstepHelper.FootstepState state = STATES.computeIfAbsent(replayId, k -> new ReplayFootstepHelper.FootstepState());
         if (state.lastTick == Integer.MIN_VALUE || Math.abs(cursorTick - state.lastTick) > 2) {
            state.reset(origin, cursorTick);
         } else if (cursorTick != state.lastTick) {
            double dx = origin.x - state.lastX;
            double dy = origin.y - state.lastY;
            double dz = origin.z - state.lastZ;
            double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
            float replayTick = replay != null ? (float)replay.getTick(cursorTick) : (float)cursorTick;
            KeyframeChannel<Double> fallFlyingChannel = replay != null && replay.keyframes != null ? replay.keyframes.state(EntityState.GLIDING) : null;
            boolean isFallFlying = entity != null && entity.isFallFlying()
               || fallFlyingChannel != null && !fallFlyingChannel.isEmpty() && (Double)fallFlyingChannel.interpolate(replayTick, 0.0) >= 0.5;
            if (isFallFlying) {
               state.lastX = origin.x;
               state.lastY = origin.y;
               state.lastZ = origin.z;
               state.lastInWater = client.world.getFluidState(BlockPos.ofFloored(origin.x, origin.y, origin.z)).isIn(FluidTags.WATER);
               state.lastOnGround = false;
               state.verticalVelocity = dy;
               state.lastTick = cursorTick;
            } else {
               BlockPos feetPos = BlockPos.ofFloored(origin.x, origin.y, origin.z);
               BlockPos groundPos = BlockPos.ofFloored(origin.x, origin.y - 0.2, origin.z);
               FluidState fluid = client.world.getFluidState(feetPos);
               boolean inWater = fluid.isIn(FluidTags.WATER);
               BlockState groundState = client.world.getBlockState(groundPos);
               boolean onGround = !groundState.isAir() && groundState.isSolidBlock(client.world, groundPos);
               if (inWater && !state.lastInWater && state.verticalVelocity < -0.15) {
                  float splashVol = (float)Math.min(1.0, Math.max(0.3F, Math.abs(state.verticalVelocity) * 1.5));
                  client.world.playSound(origin.x, origin.y, origin.z, SoundEvents.ENTITY_PLAYER_SPLASH, SoundCategory.PLAYERS, splashVol, 1.0F, false);
               } else if (inWater && horizontalDistance > 0.04) {
                  state.distanceAccumulator += horizontalDistance;
                  if (state.distanceAccumulator >= 1.6) {
                     state.distanceAccumulator = 0.0;
                     client.world.playSound(origin.x, origin.y, origin.z, SoundEvents.ENTITY_PLAYER_SWIM, SoundCategory.PLAYERS, 0.35F, 1.0F, false);
                  }
               } else if (onGround && !state.lastOnGround && state.verticalVelocity < -0.2 && !inWater) {
                  BlockSoundGroup group = groundState.getSoundGroup();
                  float fallVol = (float)Math.min(0.85F, Math.max(0.25, Math.abs(state.verticalVelocity) * 1.4F));
                  client.world.playSound(origin.x, origin.y, origin.z, group.getFallSound(), SoundCategory.PLAYERS, fallVol, group.getPitch() * 0.9F, false);
                  state.distanceAccumulator = 0.0;
               } else if (onGround && horizontalDistance > 0.015 && !inWater) {
                  boolean isSprinting = horizontalDistance > 0.26;
                  state.distanceAccumulator += horizontalDistance;
                  double stepStride = isSprinting ? 0.95 : 1.45;
                  if (state.distanceAccumulator >= stepStride) {
                     state.distanceAccumulator = 0.0;
                     BlockState stepState = client.world.getBlockState(feetPos);
                     if (stepState.isAir() || !stepState.isSolidBlock(client.world, feetPos)) {
                        stepState = groundState;
                     }

                     BlockSoundGroup group = stepState.getSoundGroup();
                     float stepVol = isSprinting ? 0.35F : 0.22F;
                     client.world.playSound(origin.x, origin.y, origin.z, group.getStepSound(), SoundCategory.PLAYERS, stepVol, group.getPitch(), false);
                  }
               } else if (horizontalDistance <= 0.01) {
                  state.distanceAccumulator = 0.0;
               }

               state.lastX = origin.x;
               state.lastY = origin.y;
               state.lastZ = origin.z;
               state.lastInWater = inWater;
               state.lastOnGround = onGround;
               state.verticalVelocity = dy;
               state.lastTick = cursorTick;
            }
         }
      }
   }

   private static final class FootstepState {
      double lastX;
      double lastY;
      double lastZ;
      boolean lastInWater;
      boolean lastOnGround;
      double verticalVelocity;
      double distanceAccumulator;
      int lastTick = Integer.MIN_VALUE;

      void reset(Vec3d origin, int tick) {
         this.lastX = origin.x;
         this.lastY = origin.y;
         this.lastZ = origin.z;
         this.lastInWater = false;
         this.lastOnGround = true;
         this.verticalVelocity = 0.0;
         this.distanceAccumulator = 0.0;
         this.lastTick = tick;
      }
   }
}
