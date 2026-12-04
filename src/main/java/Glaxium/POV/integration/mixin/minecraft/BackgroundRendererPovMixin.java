package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.actions.screeneffect.render.PovBlindnessHelper;
import Glaxium.POV.actions.screeneffect.render.PovDarknessHelper;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.render.BackgroundRenderer.FogType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BackgroundRenderer.class})
public abstract class BackgroundRendererPovMixin {
   @Shadow
   private static float field_4034;
   @Shadow
   private static float field_4033;
   @Shadow
   private static float field_4032;

   @Inject(
      method = {"render"},
      at = {@At("TAIL")}
   )
   private static void bbsPov$darkenFogColor(Camera camera, float tickDelta, ClientWorld world, int viewDistance, float skyDarkness, CallbackInfo info) {
      float darkFactor = PovDarknessHelper.resolveDarknessFactor(tickDelta);
      float blindFactor = PovBlindnessHelper.resolveBlindnessFactor(tickDelta);
      float totalFactor = Math.max(Math.max(0.0F, darkFactor), Math.max(0.0F, blindFactor));
      if (totalFactor > 0.001F) {
         float mult = 1.0F - totalFactor;
         field_4034 *= mult;
         field_4033 *= mult;
         field_4032 *= mult;
         RenderSystem.clearColor(field_4034, field_4033, field_4032, 0.0F);
      }
   }

   @Inject(
      method = {"applyFog"},
      at = {@At("TAIL")}
   )
   private static void bbsPov$applyDarknessOrBlindnessFog(
      Camera camera, FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo info
   ) {
      float blindFactor = PovBlindnessHelper.resolveBlindnessFactor(tickDelta);
      if (blindFactor > 0.001F) {
         float radius = PovBlindnessHelper.resolveBlindnessRadius(tickDelta);
         float g = MathHelper.lerp(blindFactor, viewDistance, radius);
         float fogStart = fogType == FogType.FOG_SKY ? 0.0F : -8.0F;
         RenderSystem.setShaderFogStart(fogStart);
         RenderSystem.setShaderFogEnd(g);
         RenderSystem.setShaderFogShape(FogShape.SPHERE);
      } else {
         float darkFactor = PovDarknessHelper.resolveDarknessFactor(tickDelta);
         if (darkFactor > 0.001F) {
            float radius = PovDarknessHelper.resolveDarknessRadius(tickDelta);
            float g = MathHelper.lerp(darkFactor, viewDistance, radius);
            float fogStart = fogType == FogType.FOG_SKY ? 0.0F : g * 0.75F;
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(g);
            RenderSystem.setShaderFogShape(FogShape.SPHERE);
         }
      }
   }
}
