package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.integration.access.minecraft.InGameHudVignettePovAccess;
import Glaxium.POV.playback.PovPlaybackContext;
import Glaxium.POV.replay.PovReplaySettings;
import Glaxium.POV.utils.PovEffectSuppression;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.ui.framework.UIScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({InGameHud.class})
public abstract class InGameHudPovMixin implements InGameHudVignettePovAccess {
   @Shadow
   public float field_2013;
   @Shadow
   public float field_27959;

   @Shadow
   public abstract void method_1735(DrawContext var1, Entity var2);

   @Override
   public void bbsPov$renderVignetteOverlay(DrawContext context, Entity entity) {
      this.method_1735(context, entity);
   }

   @Override
   public float bbsPov$getVignetteDarkness() {
      return this.field_2013;
   }

   @Override
   public float bbsPov$getSpyglassScale() {
      return this.field_27959;
   }

   @Unique
   private static boolean bbsPov$shouldSuppressScreenEffects() {
      return PovEffectSuppression.isBbsActive();
   }

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$suppressVanillaHudDuringPlayback(DrawContext context, float tickDelta, CallbackInfo info) {
      MinecraftClient client = MinecraftClient.getInstance();
      boolean f4Recording = BBSModClient.getVideoRecorder() != null && BBSModClient.getVideoRecorder().isRecording();
      boolean liveOverlay = f4Recording
         && (client.currentScreen != null && !(client.currentScreen instanceof UIScreen) || client.player != null && client.player.getSleepTimer() > 0);
      if (PovPlaybackContext.getActive() != null || liveOverlay) {
         info.cancel();
      }
   }

   @Inject(
      method = {"renderVignetteOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$skipHudVignetteAfterOverlay(DrawContext context, Entity entity, CallbackInfo info) {
      if (bbsPov$shouldSuppressScreenEffects()) {
         info.cancel();
      }
   }

   @Inject(
      method = {"renderPortalOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$skipHudPortalOverlay(DrawContext context, float nauseaStrength, CallbackInfo info) {
      if (bbsPov$shouldSuppressScreenEffects()) {
         info.cancel();
      }
   }

   @Inject(
      method = {"renderSpyglassOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$skipHudSpyglassOverlay(DrawContext context, float scale, CallbackInfo info) {
      if (bbsPov$shouldSuppressScreenEffects()) {
         info.cancel();
      }
   }

   @Inject(
      method = {"renderOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$skipHudCustomOverlay(DrawContext context, Identifier texture, float opacity, CallbackInfo info) {
      if (bbsPov$shouldSuppressScreenEffects()) {
         info.cancel();
      }
   }

   @Inject(
      method = {"renderStatusEffectOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$skipHudStatusEffectOverlay(DrawContext context, CallbackInfo info) {
      if (bbsPov$shouldSuppressScreenEffects()) {
         info.cancel();
      }
   }

   @Inject(
      method = {"renderCrosshair"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$hideCrosshair(DrawContext context, CallbackInfo info) {
      if (MinecraftClient.getInstance().currentScreen != null || PovPlaybackContext.getActive() != null) {
         info.cancel();
      }
   }

   @Inject(
      method = {"renderStatusEffectOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$hideStatusEffectOverlay(DrawContext context, CallbackInfo info) {
      if (PovPlaybackContext.getActive() != null || PovReplaySettings.getFilmPanel() != null) {
         info.cancel();
      }
   }
}
