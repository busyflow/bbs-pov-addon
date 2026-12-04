package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.hand.HandState;
import Glaxium.POV.hand.PovItemPose;
import Glaxium.POV.hand.editor.PovHandGizmo;
import Glaxium.POV.hand.editor.PovHandPicking;
import Glaxium.POV.hand.playback.PovHandPlayback;
import Glaxium.POV.hand.recording.LiveHandMatrixCapture;
import Glaxium.POV.hand.render.PovHandMatrices;
import Glaxium.POV.integration.access.minecraft.HeldItemRendererPovAccess;
import Glaxium.POV.mob.BBSMobHandRenderer;
import Glaxium.POV.playback.PovPlaybackContext;
import Glaxium.POV.replay.PovReplaySettings;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.utils.MatrixStackUtils;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HeldItemRenderer.class})
public class HeldItemRendererPovPickingMixin {
   @Unique
   private boolean bbsPov$startedPlayback;
   @Unique
   private boolean bbsPov$itemPosePushed;
   @Unique
   private boolean bbsPov$firstPersonItemWrapped;

   @ModifyVariable(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private int bbsPov$cameraLight(int original) {
      MinecraftClient client = MinecraftClient.getInstance();
      return client.world != null && PovHandPlayback.isHandActive(client.getTickDelta())
         ? WorldRenderer.getLightmapCoordinates(client.world, client.gameRenderer.getCamera().getBlockPos())
         : original;
   }

   @ModifyVariable(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private float bbsPov$lockRenderItemTickDelta(float originalTickDelta) {
      return PovHandPlayback.isActive() ? PovHandPlayback.getCurrentItemRenderTickDelta(originalTickDelta) : originalTickDelta;
   }

   @ModifyVariable(
      method = {"renderFirstPersonItem"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private float bbsPov$lockRenderFirstPersonItemTickDelta(float originalTickDelta) {
      return PovHandPlayback.isActive() ? PovHandPlayback.getCurrentItemRenderTickDelta(originalTickDelta) : originalTickDelta;
   }

   @Inject(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$beginItemPlayback(float tickDelta, MatrixStack matrices, Immediate consumers, ClientPlayerEntity player, int light, CallbackInfo info) {
      BBSMobHandRenderer.setCurrentConsumers(consumers);
      if (PovHandPicking.isStencilPass() && PovHandPlayback.isActive()) {
         HandState state = PovHandPlayback.getActiveState();
         HeldItemRendererPovAccess held = (HeldItemRendererPovAccess)this;
         if (state != null && player != null && !player.isInvisible()) {
            for (Hand hand : new Hand[]{Hand.MAIN_HAND, Hand.OFF_HAND}) {
               Arm arm = hand == Hand.MAIN_HAND ? state.mainArm : state.mainArm.getOpposite();
               Hand modelHand = arm == Arm.RIGHT ? Hand.MAIN_HAND : Hand.OFF_HAND;
               if (PovHandPlayback.shouldRenderModelHand(modelHand)) {
                  float equip = hand == Hand.MAIN_HAND ? 1.0F - held.bbsPov$getEquipProgressMainHand() : 1.0F - held.bbsPov$getEquipProgressOffHand();
                  float swing = arm == Arm.RIGHT ? state.rightSwingProgress : state.leftSwingProgress;
                  matrices.push();

                  try {
                     PovHandPlayback.applyHandAnimations(matrices, hand);
                     ((HeldItemRendererPovAccessor)this).bbsPov$renderArmHoldingItem(matrices, consumers, light, equip, swing, arm);
                  } finally {
                     matrices.pop();
                  }
               }
            }
         }

         BBSMobHandRenderer.setCurrentConsumers(null);
         consumers.draw();
         PovHandPlayback.renderBodyPartsForPicking(light, PovHandPicking.getStencilMap());
         info.cancel();
      } else {
         if (!PovHandPlayback.isActive()) {
            this.bbsPov$startedPlayback = PovHandPlayback.begin(tickDelta);
            if (this.bbsPov$startedPlayback) {
               matrices.push();
               matrices.loadIdentity();
               PovHandPlayback.applyTransforms(matrices);
            } else if (PovPlaybackContext.getActive() != null
               || PovReplaySettings.getFilmPanel() != null
               || BBSModClient.getCameraController().getCurrent() != null
               || PovHandPlayback.isUiScreenSuppressingHand(MinecraftClient.getInstance())) {
               BBSMobHandRenderer.setCurrentConsumers(null);
               info.cancel();
               return;
            }
         }

         if (PovHandPlayback.isActive()) {
            HandState state = PovHandPlayback.getActiveState();
            HeldItemRendererPovAccess held = (HeldItemRendererPovAccess)this;
            if (state != null && player != null) {
               float effectiveTickDelta = PovHandPlayback.getCurrentItemRenderTickDelta(tickDelta);
               float pitch = MathHelper.lerp(effectiveTickDelta, player.prevPitch, player.getPitch());
               ItemStack activeStack = player.getActiveItem();
               boolean hideOtherHand = player.isUsingItem() && (activeStack.isOf(Items.BOW) || activeStack.isOf(Items.CROSSBOW));
               boolean renderMain = !hideOtherHand || player.getActiveHand() == Hand.MAIN_HAND;
               boolean renderOff = !hideOtherHand || player.getActiveHand() == Hand.OFF_HAND;
               if (renderMain) {
                  float mainEquip = 1.0F
                     - MathHelper.lerp(effectiveTickDelta, held.bbsPov$getPrevEquipProgressMainHand(), held.bbsPov$getEquipProgressMainHand());
                  float mainSwing = state.mainArm == Arm.RIGHT ? state.rightSwingProgress : state.leftSwingProgress;
                  ((HeldItemRendererPovAccessor)this)
                     .bbsPov$renderFirstPersonItem(
                        player, effectiveTickDelta, pitch, Hand.MAIN_HAND, mainSwing, held.bbsPov$getMainHand(), mainEquip, matrices, consumers, light
                     );
               }

               if (renderOff) {
                  float offEquip = 1.0F - MathHelper.lerp(effectiveTickDelta, held.bbsPov$getPrevEquipProgressOffHand(), held.bbsPov$getEquipProgressOffHand());
                  float offSwing = state.mainArm == Arm.RIGHT ? state.leftSwingProgress : state.rightSwingProgress;
                  ((HeldItemRendererPovAccessor)this)
                     .bbsPov$renderFirstPersonItem(
                        player, effectiveTickDelta, pitch, Hand.OFF_HAND, offSwing, held.bbsPov$getOffHand(), offEquip, matrices, consumers, light
                     );
               }
            }

            this.bbsPov$finishPlaybackPass(matrices, consumers, light);
            info.cancel();
         }
      }
   }

   @Unique
   private void bbsPov$finishPlaybackPass(MatrixStack matrices, Immediate consumers, int light) {
      BBSMobHandRenderer.setCurrentConsumers(null);
      if (PovHandPlayback.isActive()) {
         int drawFramebuffer = GL11.glGetInteger(36006);
         int readFramebuffer = GL11.glGetInteger(36010);
         int[] viewport = new int[4];
         GL11.glGetIntegerv(2978, viewport);

         try {
            consumers.draw();
            GlStateManager._glBindFramebuffer(36009, drawFramebuffer);
            GlStateManager._glBindFramebuffer(36008, readFramebuffer);
            RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            if (PovHandPicking.isStencilPass()) {
               PovHandPlayback.renderBodyPartsForPicking(light, PovHandPicking.getStencilMap());
            } else {
               PovHandPlayback.renderBodyParts(light);
            }
         } catch (Exception var12) {
            GlStateManager._glBindFramebuffer(36009, drawFramebuffer);
            GlStateManager._glBindFramebuffer(36008, readFramebuffer);
            RenderSystem.viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
         }
      }

      if (this.bbsPov$startedPlayback) {
         try {
            PovHandPlayback.popTransforms(matrices);
            matrices.pop();
            PovHandGizmo.captureVisual();
            PovHandPlayback.end();
         } finally {
            this.bbsPov$startedPlayback = false;
         }
      }
   }

   @Inject(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = {@At("RETURN")}
   )
   private void bbsPov$endItemPlayback(float tickDelta, MatrixStack matrices, Immediate consumers, ClientPlayerEntity player, int light, CallbackInfo info) {
      this.bbsPov$finishPlaybackPass(matrices, consumers, light);
   }

   @ModifyVariable(
      method = {"renderFirstPersonItem"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 2
   )
   private float bbsPov$overrideSwingProgress(float originalSwingProgress, AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand) {
      if (PovHandPlayback.isActive()) {
         HandState state = PovHandPlayback.getActiveState();
         if (state != null) {
            Arm arm = hand == Hand.MAIN_HAND ? state.mainArm : state.mainArm.getOpposite();
            return arm == Arm.RIGHT ? state.rightSwingProgress : state.leftSwingProgress;
         }
      }

      return originalSwingProgress;
   }

   @Inject(
      method = {"renderFirstPersonItem"},
      at = {@At("HEAD")}
   )
   private void bbsPov$beforeRenderFirstPersonItem(
      AbstractClientPlayerEntity player,
      float tickDelta,
      float pitch,
      Hand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      CallbackInfo info
   ) {
      if (PovHandPlayback.isActive()) {
         this.bbsPov$firstPersonItemWrapped = true;
         matrices.push();
         if (!item.isEmpty() && !item.isOf(Items.FILLED_MAP)) {
            boolean isLeftHanded = hand == Hand.MAIN_HAND ? player.getMainArm() == Arm.LEFT : player.getMainArm() == Arm.RIGHT;
            PovHandPlayback.applyItemAnimations(matrices, isLeftHanded);
         } else {
            PovHandPlayback.applyHandAnimations(matrices, hand);
         }
      }
   }

   @Inject(
      method = {"renderFirstPersonItem"},
      at = {@At("RETURN")}
   )
   private void bbsPov$afterRenderFirstPersonItem(
      AbstractClientPlayerEntity player,
      float tickDelta,
      float pitch,
      Hand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      CallbackInfo info
   ) {
      if (this.bbsPov$firstPersonItemWrapped) {
         this.bbsPov$firstPersonItemWrapped = false;
         matrices.pop();
      }
   }

   @Inject(
      method = {"renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"},
      at = {@At("HEAD")}
   )
   private void bbsPov$captureLiveItemMatrix(
      LivingEntity entity,
      ItemStack item,
      ModelTransformationMode renderMode,
      boolean leftHanded,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      CallbackInfo info
   ) {
      if (LiveHandMatrixCapture.isRecording()
         && (renderMode == ModelTransformationMode.FIRST_PERSON_RIGHT_HAND || renderMode == ModelTransformationMode.FIRST_PERSON_LEFT_HAND)) {
         LiveHandMatrixCapture.captureItemRender(leftHanded, matrices.peek().getPositionMatrix());
      }
   }

   @Inject(
      method = {"renderArmHoldingItem"},
      at = {@At("HEAD")}
   )
   private void bbsPov$captureLiveArmMatrix(
      MatrixStack matrices, VertexConsumerProvider consumers, int light, float equipProgress, float swingProgress, Arm arm, CallbackInfo info
   ) {
      BBSMobHandRenderer.setCurrentConsumers(consumers);
      if (PovHandPlayback.isActive() && !this.bbsPov$firstPersonItemWrapped) {
         PovHandPlayback.applyHandAnimations(matrices, arm);
      }

      if (LiveHandMatrixCapture.isRecording()) {
         LiveHandMatrixCapture.captureArmRender(arm, matrices.peek().getPositionMatrix());
      }
   }

   @Inject(
      method = {"renderArmHoldingItem"},
      at = {@At("RETURN")}
   )
   private void bbsPov$releaseLiveArmConsumers(
      MatrixStack matrices, VertexConsumerProvider consumers, int light, float equipProgress, float swingProgress, Arm arm, CallbackInfo info
   ) {
      BBSMobHandRenderer.setCurrentConsumers(null);
   }

   @Inject(
      method = {"renderFirstPersonItem"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$renderEmptyOffHand(
      AbstractClientPlayerEntity player,
      float tickDelta,
      float pitch,
      Hand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      CallbackInfo info
   ) {
      if (PovHandPlayback.isActive() && hand == Hand.OFF_HAND && item.isEmpty() && !player.isInvisible() && !player.getMainHandStack().isOf(Items.FILLED_MAP)) {
         Arm arm = player.getMainArm().getOpposite();
         if (PovHandPlayback.shouldRenderArm(arm)) {
            matrices.push();

            try {
               ((HeldItemRendererPovAccessor)this).bbsPov$renderArmHoldingItem(matrices, consumers, light, equipProgress, swingProgress, arm);
            } finally {
               matrices.pop();
            }

            info.cancel();
         }
      }
   }

   @Redirect(
      method = {"renderFirstPersonItem"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;isUsingSpyglass()Z"
      )
   )
   private boolean bbsPov$neverHideSpyglassHand(AbstractClientPlayerEntity player) {
      return PovHandPlayback.isActive() ? false : player.isUsingSpyglass();
   }

   @Redirect(
      method = {"renderFirstPersonItem"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/item/ItemStack;getUseAction()Lnet/minecraft/util/UseAction;"
      )
   )
   private UseAction bbsPov$overrideUseAction(ItemStack stack) {
      UseAction original = stack.getUseAction();
      if (PovHandPlayback.isActive()) {
         HandState state = PovHandPlayback.getActiveState();
         if (state != null && state.usingItem && original == UseAction.NONE) {
            return UseAction.EAT;
         }
      }

      return original;
   }

   @Redirect(
      method = {"applyEatOrDrinkTransformation"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/item/ItemStack;getMaxUseTime()I"
      )
   )
   private int bbsPov$overrideMaxUseTime(ItemStack stack) {
      int original = stack.getMaxUseTime();
      return PovHandPlayback.isActive() && original <= 0 ? 32 : original;
   }

   @Inject(
      method = {"renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"},
      at = {@At("HEAD")}
   )
   private void bbsPov$applyItemPose(
      LivingEntity entity,
      ItemStack stack,
      ModelTransformationMode mode,
      boolean leftHanded,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      CallbackInfo info
   ) {
      this.bbsPov$itemPosePushed = false;
      if (PovHandPlayback.isActive() && !PovHandPicking.isStencilPass()) {
         String bone = PovHandPlayback.getItemBone(leftHanded);
         PoseTransform transform = PovHandPlayback.getItemPose(leftHanded);
         Matrix4f origin = new Matrix4f(matrices.peek().getPositionMatrix());
         matrices.push();
         if (!this.bbsPov$firstPersonItemWrapped
            && (mode == ModelTransformationMode.FIRST_PERSON_RIGHT_HAND || mode == ModelTransformationMode.FIRST_PERSON_LEFT_HAND)) {
            PovHandPlayback.applyItemAnimations(matrices, leftHanded);
         }

         PovItemPose.apply(matrices, transform);
         this.bbsPov$itemPosePushed = true;
         PovHandMatrices.captureItem(bone, origin, matrices.peek().getPositionMatrix());
         MinecraftClient client = MinecraftClient.getInstance();
         BakedModel model = client.getItemRenderer().getModel(stack, entity.getWorld(), entity, entity.getId());
         MatrixStack itemBounds = new MatrixStack();
         MatrixStackUtils.multiply(itemBounds, matrices.peek().getPositionMatrix());
         model.getTransformation().getTransformation(mode).apply(leftHanded, itemBounds);
         itemBounds.translate(-0.5F, -0.5F, -0.5F);
         PovHandPicking.captureItemBounds(bone, itemBounds.peek().getPositionMatrix());
      }
   }

   @Inject(
      method = {"renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"},
      at = {@At("RETURN")}
   )
   private void bbsPov$restoreItemPose(
      LivingEntity entity,
      ItemStack stack,
      ModelTransformationMode mode,
      boolean leftHanded,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      CallbackInfo info
   ) {
      if (this.bbsPov$itemPosePushed) {
         matrices.pop();
         this.bbsPov$itemPosePushed = false;
      }
   }

   @Inject(
      method = {"renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$hideItemFromHandStencil(
      LivingEntity entity,
      ItemStack stack,
      ModelTransformationMode mode,
      boolean leftHanded,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      CallbackInfo info
   ) {
      if (PovHandPicking.isStencilPass()) {
         info.cancel();
      }
   }
}
