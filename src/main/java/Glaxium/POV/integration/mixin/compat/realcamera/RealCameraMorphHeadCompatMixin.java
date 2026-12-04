package Glaxium.POV.integration.mixin.compat.realcamera;

import Glaxium.POV.replay.PovRealView;
import java.lang.reflect.Method;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   value = {PlayerEntityRenderer.class},
   priority = 950
)
public abstract class RealCameraMorphHeadCompatMixin {
   @Unique
   private static Method bbsPov$isActiveMethod = null;
   @Unique
   private static boolean bbsPov$checkedMethod = false;

   @Unique
   private static boolean bbsPov$isRealCameraActive() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client == null || client.player == null) {
         return false;
      } else if (!client.options.getPerspective().isFirstPerson()) {
         return false;
      } else {
         if (!bbsPov$checkedMethod) {
            bbsPov$checkedMethod = true;

            try {
               Class<?> coreClass = Class.forName("com.xtracr.realcamera.RealCameraCore");
               bbsPov$isActiveMethod = coreClass.getMethod("isActive");
            } catch (Throwable var2) {
            }
         }

         if (bbsPov$isActiveMethod != null) {
            try {
               return (Boolean)bbsPov$isActiveMethod.invoke(null);
            } catch (Throwable var3) {
            }
         }

         return false;
      }
   }

   @Inject(
      method = {"render*"},
      at = {@At("HEAD")}
   )
   private void bbsPov$beforeRenderPlayer(
      AbstractClientPlayerEntity player, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo info
   ) {
      if (player == MinecraftClient.getInstance().player && bbsPov$isRealCameraActive()) {
         PovRealView.setHeadSuppressed(true);
      }
   }

   @Inject(
      method = {"render*"},
      at = {@At("RETURN")}
   )
   private void bbsPov$afterRenderPlayer(
      AbstractClientPlayerEntity player, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo info
   ) {
      if (player == MinecraftClient.getInstance().player) {
         PovRealView.setHeadSuppressed(false);
      }
   }
}
