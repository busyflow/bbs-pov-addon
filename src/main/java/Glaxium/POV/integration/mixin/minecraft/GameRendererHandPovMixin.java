package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.actions.screeneffect.render.PovSpyglassZoomHelper;
import Glaxium.POV.editor.UIPovHandEditor;
import Glaxium.POV.hand.HandState;
import Glaxium.POV.hand.editor.PovHandGizmo;
import Glaxium.POV.hand.editor.PovHandPicking;
import Glaxium.POV.hand.playback.PovHandPlayback;
import Glaxium.POV.hand.render.PovHandDepthManager;
import Glaxium.POV.playback.PovPlaybackContext;
import Glaxium.POV.replay.PovReplaySettings;
import com.mojang.blaze3d.systems.RenderSystem;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.ui.utils.Area;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilderStorage;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {GameRenderer.class},
   priority = 200
)
public abstract class GameRendererHandPovMixin {
   @Shadow
   @Final
   private MinecraftClient field_4015;
   @Shadow
   @Final
   private BufferBuilderStorage field_20948;
   @Shadow
   @Final
   private LightmapTextureManager field_4028;
   @Shadow
   @Final
   public HeldItemRenderer field_4012;

   @Inject(
      method = {"renderHand"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$renderHandBeforeBbsCancellation(MatrixStack matrices, Camera camera, float tickDelta, CallbackInfo info) {
      if (UIPovHandEditor.isActive()) {
         info.cancel();
      } else {
         boolean irisShaders = BBSRendering.isIrisShadersEnabled();
         boolean handActive = PovHandPlayback.isHandActive(tickDelta);
         if (irisShaders && handActive) {
            info.cancel();
         } else if (!PovHandPlayback.begin(tickDelta)) {
            if (PovPlaybackContext.getActive() != null
               || PovReplaySettings.getFilmPanel() != null
               || BBSModClient.getCameraController().getCurrent() != null
               || PovHandPlayback.isUiScreenSuppressingHand(this.field_4015)) {
               info.cancel();
            }
         } else {
            HandState state = PovHandPlayback.getActiveState();
            boolean worldInteraction = state != null && state.worldInteraction;
            boolean replayInteraction = state != null && state.replayInteraction;
            ClientPlayerEntity player = this.field_4015.player;
            if (player == null) {
               PovHandPlayback.end();
            } else {
               GameRenderer renderer = (GameRenderer)(Object)this;
               boolean inHandEditor = UIPovHandEditor.isActive();
               float zoomMultiplier = inHandEditor ? 1.0F : PovSpyglassZoomHelper.resolveZoomMultiplier(tickDelta);
               double fov = Math.max(1.0, 70.0 * (double)zoomMultiplier);
               Matrix4f handProjection = renderer.getBasicProjectionMatrix(fov);
               int videoWidth = BBSRendering.isCustomSize() ? BBSRendering.getVideoWidth() : this.field_4015.getWindow().getFramebufferWidth();
               int videoHeight = BBSRendering.isCustomSize() ? BBSRendering.getVideoHeight() : this.field_4015.getWindow().getFramebufferHeight();
               Area editorFrame = inHandEditor && UIPovHandEditor.getActive() != null ? UIPovHandEditor.getActive().getFrameArea() : null;
               if (inHandEditor && editorFrame != null) {
                  RenderSystem.clearColor(0.094F, 0.094F, 0.094F, 1.0F);
                  RenderSystem.clear(16640, MinecraftClient.IS_SYSTEM_MAC);
                  double scale = this.field_4015.getWindow().getScaleFactor();
                  int vx = (int)Math.round((double)editorFrame.x * scale);
                  int vy = (int)Math.round((double)(this.field_4015.getWindow().getScaledHeight() - (editorFrame.y + editorFrame.h)) * scale);
                  int vw = (int)Math.round((double)editorFrame.w * scale);
                  int vh = (int)Math.round((double)editorFrame.h * scale);
                  RenderSystem.viewport(vx, vy, vw, vh);
                  handProjection.setPerspective((float)Math.toRadians(fov), 1.7777778F, 0.05F, 100.0F);
               } else {
                  if (videoWidth > 0 && videoHeight > 0) {
                     float aspect = (float)videoWidth / (float)videoHeight;
                     handProjection.m00(handProjection.m11() / aspect);
                  }

                  PovHandDepthManager.prepareDepthForHand(worldInteraction, replayInteraction);
               }

               RenderSystem.backupProjectionMatrix();
               renderer.loadProjectionMatrix(handProjection);

               PovHandPicking.captureProjection(RenderSystem.getProjectionMatrix());
               matrices.push();
               matrices.loadIdentity();
               this.field_4028.enable();
               RenderSystem.enableDepthTest();
               RenderSystem.depthMask(true);
               RenderSystem.depthFunc(515);

               try {
                  Immediate consumers = this.field_20948.getEntityVertexConsumers();
                  int light = this.field_4015.world == null ? 15728880 : WorldRenderer.getLightmapCoordinates(this.field_4015.world, camera.getBlockPos());
                  PovHandPlayback.render(this.field_4012, tickDelta, matrices, consumers, player, light);
                  RenderSystem.enableDepthTest();
                  RenderSystem.depthMask(true);
                  RenderSystem.depthFunc(515);
                  consumers.draw();
                  PovHandGizmo.captureVisual();
               } finally {
                  RenderSystem.restoreProjectionMatrix();
                  if (inHandEditor) {
                     RenderSystem.viewport(0, 0, this.field_4015.getWindow().getFramebufferWidth(), this.field_4015.getWindow().getFramebufferHeight());
                     RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
                  }

                  PovHandDepthManager.endHandDepth(worldInteraction, replayInteraction);
                  this.field_4028.disable();
                  DiffuseLighting.disableGuiDepthLighting();
                  RenderSystem.resetTextureMatrix();
                  RenderSystem.activeTexture(33984);
                  RenderSystem.colorMask(true, true, true, true);
                  RenderSystem.defaultBlendFunc();
                  RenderSystem.enableBlend();
                  matrices.pop();
                  PovHandPlayback.end();
               }

               info.cancel();
            }
         }
      }
   }
}
