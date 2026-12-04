package Glaxium.POV.playback.sound;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

public class ReplayElytraSoundInstance extends MovingSoundInstance {
   private static final float MAX_DISTANCE = 28.0F;
   private static final float REF_DISTANCE = 1.0F;
   private int ticks;
   private boolean active = true;
   private Vec3d pos;
   private double currentSpeed = 0.0;
   private float targetVolume = 0.7F;
   private float targetPitch = 1.0F;

   public ReplayElytraSoundInstance(Vec3d origin) {
      super(SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.PLAYERS, SoundInstance.createRandom());
      this.repeat = true;
      this.repeatDelay = 0;
      Vec3d safePos = origin != null
            && !Double.isNaN(origin.x)
            && !Double.isInfinite(origin.x)
            && !Double.isNaN(origin.y)
            && !Double.isInfinite(origin.y)
            && !Double.isNaN(origin.z)
            && !Double.isInfinite(origin.z)
         ? origin
         : Vec3d.ZERO;
      this.pos = safePos;
      this.x = safePos.x;
      this.y = safePos.y;
      this.z = safePos.z;
      this.volume = this.calculateVolume(0.0);
      this.pitch = 1.0F;
   }

   public void update(Vec3d pos, double speed) {
      if (pos != null
         && !Double.isNaN(pos.x)
         && !Double.isInfinite(pos.x)
         && !Double.isNaN(pos.y)
         && !Double.isInfinite(pos.y)
         && !Double.isNaN(pos.z)
         && !Double.isInfinite(pos.z)) {
         this.pos = pos;
         this.x = pos.x;
         this.y = pos.y;
         this.z = pos.z;
      }

      this.currentSpeed = !Double.isNaN(speed) && !Double.isInfinite(speed) ? speed : 0.0;
      this.active = true;
      this.updateTargets();
   }

   private void updateTargets() {
      float speedNorm = (float)Math.max(0.0, Math.min(2.0, this.currentSpeed));
      float baseVolume = Math.max(0.4F, Math.min(1.0F, 0.3F + speedNorm * 0.45F));
      this.targetPitch = Math.max(0.8F, Math.min(1.25F, 0.8F + speedNorm * 0.3F));
      float distanceFactor = this.getDistanceFactor();
      this.targetVolume = baseVolume * distanceFactor;
   }

   private float getDistanceFactor() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client != null && this.pos != null) {
         Vec3d cameraPos = null;
         if (client.gameRenderer != null) {
            Camera camera = client.gameRenderer.getCamera();
            if (camera != null && camera.isReady()) {
               cameraPos = camera.getPos();
            }
         }

         if (cameraPos == null && client.cameraEntity != null) {
            cameraPos = client.cameraEntity.getPos();
         }

         if (cameraPos == null && client.player != null) {
            cameraPos = client.player.getPos();
         }

         if (cameraPos == null) {
            return 1.0F;
         } else {
            double dist = cameraPos.distanceTo(this.pos);
            if (dist <= 1.0) {
               return 1.0F;
            } else if (dist >= 28.0) {
               return 0.0F;
            } else {
               float progress = (float)((dist - 1.0) / 27.0);
               return Math.max(0.0F, Math.min(1.0F, 1.0F - progress));
            }
         }
      } else {
         return 1.0F;
      }
   }

   private float calculateVolume(double speed) {
      float speedNorm = (float)Math.max(0.0, Math.min(2.0, speed));
      float baseVolume = Math.max(0.4F, Math.min(1.0F, 0.3F + speedNorm * 0.45F));
      return baseVolume * this.getDistanceFactor();
   }

   public void stopSound() {
      this.active = false;
      this.setDone();
   }

   public void tick() {
      this.ticks++;
      if (!this.active) {
         this.setDone();
      } else {
         if (this.pos != null) {
            this.x = this.pos.x;
            this.y = this.pos.y;
            this.z = this.pos.z;
         }

         this.updateTargets();
         this.volume = this.volume + (this.targetVolume - this.volume) * 0.25F;
         this.pitch = this.pitch + (this.targetPitch - this.pitch) * 0.25F;
         if (!Float.isNaN(this.volume) && !Float.isInfinite(this.volume)) {
            this.volume = Math.max(0.0F, Math.min(1.0F, this.volume));
         } else {
            this.volume = 0.5F;
         }

         if (!Float.isNaN(this.pitch) && !Float.isInfinite(this.pitch)) {
            this.pitch = Math.max(0.5F, Math.min(2.0F, this.pitch));
         } else {
            this.pitch = 1.0F;
         }
      }
   }
}
