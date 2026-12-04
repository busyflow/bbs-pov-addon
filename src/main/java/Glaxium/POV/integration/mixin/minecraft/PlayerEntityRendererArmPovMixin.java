package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.mob.BBSMobHandRenderer;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PlayerEntityRenderer.class},
   priority = 900
)
public abstract class PlayerEntityRendererArmPovMixin {
   @Inject(
      method = {"renderArm"},
      at = {@At("HEAD")}
   )
   private void bbsPov$captureArmConsumers(
      MatrixStack matrices,
      VertexConsumerProvider vertexConsumers,
      int light,
      AbstractClientPlayerEntity player,
      ModelPart arm,
      ModelPart sleeve,
      CallbackInfo info
   ) {
      BBSMobHandRenderer.setCurrentConsumers(vertexConsumers);
   }

   @Inject(
      method = {"renderArm"},
      at = {@At("RETURN")}
   )
   private void bbsPov$releaseArmConsumers(
      MatrixStack matrices,
      VertexConsumerProvider vertexConsumers,
      int light,
      AbstractClientPlayerEntity player,
      ModelPart arm,
      ModelPart sleeve,
      CallbackInfo info
   ) {
      BBSMobHandRenderer.setCurrentConsumers(null);
   }
}
