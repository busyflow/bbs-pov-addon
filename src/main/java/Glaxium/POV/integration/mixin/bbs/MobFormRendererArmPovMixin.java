package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.bodypart.PovBodyPartRenderer;
import Glaxium.POV.editor.UIPovHandEditor;
import Glaxium.POV.hand.editor.PovHandPicking;
import Glaxium.POV.hand.playback.PovHandPlayback;
import Glaxium.POV.hand.render.PovHandMatrices;
import Glaxium.POV.mob.BBSMobHandRenderer;
import Glaxium.POV.mob.MobFormRendererPovAccess;
import com.mojang.blaze3d.systems.RenderSystem;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.entities.MCEntity;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.FormRenderType;
import mchorse.bbs_mod.forms.renderers.FormRenderer;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.forms.renderers.MobFormRenderer;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.ui.framework.elements.utils.StencilMap;
import mchorse.bbs_mod.utils.MatrixStackUtils;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {MobFormRenderer.class},
   remap = false
)
public abstract class MobFormRendererArmPovMixin extends FormRenderer<MobForm> implements PovBodyPartRenderer, MobFormRendererPovAccess {
   @Shadow
   private Entity entity;

   public MobFormRendererArmPovMixin(MobForm form) {
      super(form);
   }

   @Override
   public void bbsPov$renderBodyPartDirect(BodyPart part, FormRenderingContext context) {
      this.renderBodyPart(part, context);
   }

   public boolean renderArm(MatrixStack matrices, int light, AbstractClientPlayerEntity player, Hand hand) {
      return BBSMobHandRenderer.renderArm((MobFormRenderer)(Object)this, matrices, light, player, hand) ? true : super.renderArm(matrices, light, player, hand);
   }

   @Inject(
      method = {"render3D"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$renderMobArmsInHandEditor(FormRenderingContext context, CallbackInfo info) {
      if (UIPovHandEditor.isActive()) {
         UIPovHandEditor editor = UIPovHandEditor.getActive();
         if (editor == null || editor.getRootForm() != this.form) {
            return;
         }

         info.cancel();
         boolean prevSuppress = PovHandPlayback.suppressFormTransform;
         PovHandPlayback.suppressFormTransform = true;

         try {
            BBSMobHandRenderer.renderInHandEditor((MobFormRenderer)(Object)this, context);
         } finally {
            PovHandPlayback.suppressFormTransform = prevSuppress;
         }
      }
   }

   @Inject(
      method = {"renderBodyParts"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$cancelNativeBodyPartsInHandEditor(FormRenderingContext context, CallbackInfo info) {
      if (UIPovHandEditor.isActive()) {
         UIPovHandEditor editor = UIPovHandEditor.getActive();
         if (editor != null && editor.getRootForm() != null && this.form == editor.getRootForm()) {
            info.cancel();
         }
      }
   }

   @Override
   public void bbsPov$renderBodyParts(int light, StencilMap stencilMap) {
      if (!UIPovHandEditor.isActive() && this.form != null && ((MobForm)this.form).parts != null) {
         int partIndex = 0;
         boolean prevSuppress = PovHandPlayback.suppressFormTransform;
         PovHandPlayback.suppressFormTransform = true;

         try {
            for (BodyPart part : ((MobForm)this.form).parts.getAllTyped()) {
               Form partForm = part.getForm();
               if (partForm != null && (Boolean)partForm.visible.get()) {
                  MatrixStack stack = new MatrixStack();
                  String bone = (String)part.bone.get();
                  if (bone != null && !bone.isBlank()) {
                     Matrix4f parent = PovHandMatrices.getFull(bone);
                     if (parent == null) {
                        partIndex++;
                        continue;
                     }

                     MatrixStackUtils.multiply(stack, parent);
                  } else {
                     stack.translate(0.0F, -0.75F, -1.2F);
                     stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
                  }

                  float transition = PovHandPlayback.getActiveTransition();
                  IEntity bbsEntity = this.entity != null ? new MCEntity(this.entity) : null;
                  FormRenderingContext context = new FormRenderingContext()
                     .set(FormRenderType.ITEM_FP, bbsEntity, stack, light, OverlayTexture.DEFAULT_UV, transition)
                     .stencilMap(stencilMap);
                  if (stencilMap != null) {
                     PovHandPicking.registerBodyPart(partForm, partIndex);
                  }

                  boolean depthTest = GL11.glIsEnabled(2929);
                  boolean depthWrite = GL11.glGetBoolean(2930);
                  int depthFunction = GL11.glGetInteger(2932);

                  try {
                     RenderSystem.enableDepthTest();
                     RenderSystem.depthMask(true);
                     RenderSystem.depthFunc(515);
                     this.renderBodyPart(part, context);
                  } finally {
                     RenderSystem.depthFunc(depthFunction == 519 ? 515 : depthFunction);
                     RenderSystem.depthMask(depthWrite);
                     if (depthTest) {
                        RenderSystem.enableDepthTest();
                     } else {
                        RenderSystem.disableDepthTest();
                     }
                  }

                  partIndex++;
               } else {
                  partIndex++;
               }
            }

            if (stencilMap == null) {
               IEntity bbsEntity = this.entity != null ? new MCEntity(this.entity) : null;
               this.bbsPov$captureBodyPartRecursive(this.form, bbsEntity, "");
            }
         } finally {
            PovHandPlayback.suppressFormTransform = prevSuppress;
         }
      }
   }

   @Unique
   private void bbsPov$captureBodyPartRecursive(Form form, IEntity entity, String parentPath) {
      if (form != null && form.parts != null) {
         for (BodyPart part : form.parts.getAllTyped()) {
            Form partForm = part.getForm();
            if (partForm != null && (Boolean)partForm.visible.get()) {
               String bone = (String)part.bone.get();
               MatrixStack attachment = new MatrixStack();
               attachment.loadIdentity();
               if (parentPath != null && !parentPath.isEmpty()) {
                  Matrix4f parent = bone != null && !bone.isBlank() ? PovHandMatrices.getFull(parentPath + "/" + bone) : PovHandMatrices.getFull(parentPath);
                  if (parent == null) {
                     parent = PovHandMatrices.getFull(parentPath);
                  }

                  if (parent != null) {
                     MatrixStackUtils.multiply(attachment, parent);
                  }
               } else if (bone != null && !bone.isBlank()) {
                  Matrix4f parentx = PovHandMatrices.getFull(bone);
                  if (parentx != null) {
                     MatrixStackUtils.multiply(attachment, parentx);
                  }
               } else {
                  attachment.translate(0.0F, -0.75F, -1.2F);
                  attachment.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
               }

               String formPath = FormUtils.getPath(partForm);
               if (partForm instanceof ModelForm && FormUtilsClient.getRenderer(partForm) instanceof ModelFormRenderer modelRenderer) {
                  PovHandMatrices.captureBodyPart(formPath, modelRenderer, part.getRenderEntity(entity), attachment, (Transform)part.transform.get());
                  MatrixStackUtils.applyTransform(attachment, (Transform)part.transform.get());
                  this.bbsPov$captureBodyPartRecursive(partForm, entity, formPath);
               } else {
                  Matrix4f baseMat = new Matrix4f(attachment.peek().getPositionMatrix());
                  PovHandMatrices.captureGenericBodyPart(formPath, baseMat, (Transform)part.transform.get());
               }
            }
         }
      }
   }
}
