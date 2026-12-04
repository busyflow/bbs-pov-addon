package Glaxium.POV.integration.mixin.compat.iris;

import Glaxium.POV.editor.UIPovHandEditor;
import Glaxium.POV.hand.HandState;
import Glaxium.POV.hand.editor.PovHandPicking;
import Glaxium.POV.hand.playback.PovHandPlayback;
import Glaxium.POV.hand.render.PovHandDepthManager;
import Glaxium.POV.replay.PovReplaySettings;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.utils.iris.IrisUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"net.irisshaders.iris.pathways.HandRenderer"},
   remap = false
)
public class IrisHandRendererPovMixin {
   @Inject(
      method = {"setupGlState"},
      at = {@At("TAIL")}
   )
   private void bbsPov$fixedHandProjection(CallbackInfo info) {
      MinecraftClient client = MinecraftClient.getInstance();
      float tickDelta = client.getTickDelta();
      if (PovHandPlayback.isHandActive(tickDelta)) {
         if (!PovHandPlayback.isActive()) {
            PovHandPlayback.begin(tickDelta);
         }

         GameRenderer renderer = client.gameRenderer;
         Matrix4f projection = renderer.getBasicProjectionMatrix(70.0);
         int width = BBSRendering.isCustomSize() ? BBSRendering.getVideoWidth() : client.getWindow().getFramebufferWidth();
         int height = BBSRendering.isCustomSize() ? BBSRendering.getVideoHeight() : client.getWindow().getFramebufferHeight();
         if (width > 0 && height > 0) {
            projection.m00(projection.m11() / ((float)width / (float)height));
         }

         HandState state = PovHandPlayback.getActiveState();
         boolean worldInteraction = state != null && state.worldInteraction;
         boolean replayInteraction = state != null && state.replayInteraction;
         Matrix4f irisProjection = new Matrix4f().scaling(1.0F, 1.0F, 0.125F).mul(projection);
         renderer.loadProjectionMatrix(irisProjection);
         PovHandPicking.captureProjection(projection);
         if (!PovHandDepthManager.hasSavedSceneDepth()) {
            PovHandDepthManager.prepareIrisHandDepth(worldInteraction, replayInteraction);
         }
      }
   }

   @Inject(
      method = {"canRender"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$forceCanRenderInFilm(CallbackInfoReturnable<Boolean> info) {
      MinecraftClient client = MinecraftClient.getInstance();
      float tickDelta = client.getTickDelta();
      if (UIPovHandEditor.isActive()) {
         info.setReturnValue(false);
      } else {
         boolean handActive = PovHandPlayback.isHandActive(tickDelta);
         if (handActive) {
            info.setReturnValue(true);
         } else {
            if (PovReplaySettings.getFilmPanel() != null
               || BBSModClient.getCameraController().getCurrent() != null
               || PovHandPlayback.isUiScreenSuppressingHand(client)) {
               info.setReturnValue(false);
            }
         }
      }
   }

   @Inject(
      method = {"isRenderingSolid"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$overrideIsRenderingSolid(CallbackInfoReturnable<Boolean> info) {
      if (PovHandPicking.isStencilPass() || IrisUtils.isRenderingOffscreen()) {
         info.setReturnValue(true);
      }
   }

   @Inject(
      method = {"isHandTranslucent"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$overrideIsHandTranslucent(CallbackInfoReturnable<Boolean> info) {
      if (PovHandPicking.isStencilPass() || IrisUtils.isRenderingOffscreen()) {
         info.setReturnValue(false);
      }
   }

   @Inject(
      method = {"renderSolid"},
      at = {@At("HEAD")}
   )
   private void bbsPov$beginSolidHand(CallbackInfo info) {
      MinecraftClient client = MinecraftClient.getInstance();
      float tickDelta = client.getTickDelta();
      if (PovHandPlayback.isHandActive(tickDelta) && !PovHandPlayback.isActive() && !PovHandPlayback.isActive()) {
         PovHandPlayback.begin(tickDelta);
      }
   }

   @Inject(
      method = {"renderSolid"},
      at = {@At("RETURN")}
   )
   private void bbsPov$endSolidHand(CallbackInfo info) {
      HandState state = PovHandPlayback.getActiveState();
      boolean worldInteraction = state != null && state.worldInteraction;
      boolean replayInteraction = state != null && state.replayInteraction;
      if (PovHandDepthManager.hasSavedSceneDepth()) {
         PovHandDepthManager.endIrisHandDepth(worldInteraction, replayInteraction);
      }
   }

   @Inject(
      method = {"renderTranslucent"},
      at = {@At("HEAD")}
   )
   private void bbsPov$beginTranslucentHand(CallbackInfo info) {
      MinecraftClient client = MinecraftClient.getInstance();
      float tickDelta = client.getTickDelta();
      if (PovHandPlayback.isHandActive(tickDelta) && !PovHandPlayback.isActive() && !PovHandPlayback.isActive()) {
         PovHandPlayback.begin(tickDelta);
      }
   }

   @Inject(
      method = {"renderTranslucent"},
      at = {@At("RETURN")}
   )
   private void bbsPov$endTranslucentHand(CallbackInfo info) {
      HandState state = PovHandPlayback.getActiveState();
      boolean worldInteraction = state != null && state.worldInteraction;
      boolean replayInteraction = state != null && state.replayInteraction;
      if (PovHandDepthManager.hasSavedSceneDepth()) {
         PovHandDepthManager.endIrisHandDepth(worldInteraction, replayInteraction);
      }

      if (PovHandPlayback.isActive()) {
         PovHandPlayback.end();
      }
   }
}
