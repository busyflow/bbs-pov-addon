package Glaxium.POV.mob;

import Glaxium.POV.hand.editor.PovHandPicking;
import Glaxium.POV.hand.playback.PovHandPlayback;
import Glaxium.POV.hand.render.PovHandMatrices;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.client.BBSShaders;
import mchorse.bbs_mod.cubic.model.ArmorSlot;
import mchorse.bbs_mod.forms.CustomVertexConsumerProvider;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.entities.MCEntity;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.renderers.FormRenderer;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.forms.renderers.MobFormRenderer;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.forms.renderers.mob.MobPickerVertexConsumer;
import mchorse.bbs_mod.forms.renderers.mob.MobPoseApplier;
import mchorse.bbs_mod.forms.renderers.mob.MobRig;
import mchorse.bbs_mod.forms.renderers.mob.MobRigs;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.framework.elements.utils.StencilMap;
import mchorse.bbs_mod.utils.MatrixStackUtils;
import mchorse.bbs_mod.utils.pose.Pose;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

public class BBSMobHandRenderer {
   private static final Map<EntityType<?>, LivingEntity> DUMMY_ENTITIES = new HashMap<>();
   private static VertexConsumerProvider currentConsumers;

   private static BBSMobHandRenderer.Resolved resolve(MobForm form) {
      String mobIdStr = (String)form.mobID.get();
      if (mobIdStr != null && !mobIdStr.isEmpty()) {
         Identifier id = Identifier.tryParse(mobIdStr);
         EntityType<?> type = id != null ? (EntityType)Registries.ENTITY_TYPE.get(id) : null;
         if (type == null) {
            return null;
         } else {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.world == null) {
               return null;
            } else {
               LivingEntity dummy = DUMMY_ENTITIES.computeIfAbsent(type, t -> {
                  try {
                     return t.create(client.world) instanceof LivingEntity l ? l : null;
                  } catch (Throwable var4x) {
                     return null;
                  }
               });
               if (dummy == null) {
                  return null;
               } else if (client.getEntityRenderDispatcher().getRenderer(dummy) instanceof LivingEntityRenderer<?, ?> livingRenderer) {
                  EntityModel<LivingEntity> model = (EntityModel<LivingEntity>)livingRenderer.getModel();
                  if (model == null) {
                     return null;
                  } else {
                     MobRig rig = MobRigs.of(model);
                     return rig == null
                        ? null
                        : new BBSMobHandRenderer.Resolved(dummy, (LivingEntityRenderer<LivingEntity, EntityModel<LivingEntity>>)livingRenderer, model, rig);
                  }
               } else {
                  return null;
               }
            }
         }
      } else {
         return null;
      }
   }

   public static Link defaultTexture(MobForm form) {
      BBSMobHandRenderer.Resolved r = form == null ? null : resolve(form);
      if (r == null) {
         return null;
      } else {
         Identifier texture = r.renderer().getTexture(r.dummy());
         return texture == null ? null : new Link(texture.getNamespace(), texture.getPath());
      }
   }

   private static Pose mergedPose(MobForm form) {
      Pose formPose = (Pose)form.pose.get();
      MobHandProvider provider = BBSMobHandConfig.get(form);
      Pose defaultPose = provider != null ? provider.getDefaultPose() : null;
      Pose base = null;
      if (formPose != null && defaultPose != null && !defaultPose.isEmpty()) {
         base = new Pose();
         base.copy(defaultPose);

         for (Entry<String, PoseTransform> entry : formPose.transforms.entrySet()) {
            PoseTransform basePt = base.getOrCreate(entry.getKey());
            PoseTransform userPt = entry.getValue();
            basePt.visible = basePt.visible & userPt.visible;
            basePt.translate.add(userPt.translate);
            basePt.scale.add(userPt.scale).sub(1.0F, 1.0F, 1.0F);
            basePt.addRotation(userPt);
         }
      } else if (formPose != null) {
         base = formPose;
      } else if (defaultPose != null) {
         base = defaultPose;
      }

      return base == null && form.poseOverlay.get() == null && form.additionalOverlays.isEmpty()
         ? null
         : MobPoseApplier.merge(base == null ? new Pose() : base, (Pose)form.poseOverlay.get(), form.additionalOverlays);
   }

   private static void drawPart(
      BBSMobHandRenderer.Resolved r,
      MobForm form,
      ArmorSlot slot,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      StencilMap stencil,
      boolean capture,
      Matrix4f editorSceneBase
   ) {
      ModelPart part = resolvePart(r.rig(), slot.group);
      if (part != null) {
         r.model().handSwingProgress = 0.0F;
         r.model().setAngles(r.dummy(), 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         matrices.push();
         MatrixStackUtils.applyTransform(matrices, slot.transform);
         Matrix4f baseFrame = new Matrix4f(matrices.peek().getPositionMatrix());
         float originalPitch = part.pitch;
         float originalYaw = part.yaw;
         float originalRoll = part.roll;
         float originalPivotX = part.pivotX;
         float originalPivotY = part.pivotY;
         float originalPivotZ = part.pivotZ;
         float originalXScale = part.xScale;
         float originalYScale = part.yScale;
         float originalZScale = part.zScale;
         boolean originalVisible = part.visible;

         try {
            part.visible = true;
            part.pitch = 0.0F;
            String canonicalName = r.rig() != null ? r.rig().name(part) : null;
            if (canonicalName == null || canonicalName.isEmpty()) {
               canonicalName = slot.group;
            }

            Pose merged = mergedPose(form);
            PoseTransform pt = null;
            if (merged != null) {
               pt = r.rig().resolve(merged, canonicalName);
               if (pt == null && !canonicalName.equals(slot.group)) {
                  pt = r.rig().resolve(merged, slot.group);
               }

               if (pt != null) {
                  Vector3f rotation = pt.getEulerRotation(new Vector3f());
                  part.pitch = part.pitch + rotation.x;
                  part.yaw = part.yaw + rotation.y;
                  part.roll = part.roll + rotation.z;
                  part.pivotX = part.pivotX + pt.translate.x;
                  part.pivotY = part.pivotY + pt.translate.y;
                  part.pivotZ = part.pivotZ + pt.translate.z;
                  part.xScale = part.xScale + (pt.scale.x - 1.0F);
                  part.yScale = part.yScale + (pt.scale.y - 1.0F);
                  part.zScale = part.zScale + (pt.scale.z - 1.0F);
               }
            }

            if (capture) {
               matrices.push();
               part.rotate(matrices);
               Matrix4f joint = new Matrix4f(matrices.peek().getPositionMatrix());
               matrices.pop();
               matrices.push();
               matrices.translate(part.pivotX / 16.0F, part.pivotY / 16.0F, part.pivotZ / 16.0F);
               Matrix4f pivotFrame = new Matrix4f(matrices.peek().getPositionMatrix());
               matrices.pop();
               Vector3f evaluatedRot = pt != null ? pt.getEulerRotation(new Vector3f()) : new Vector3f();
               Matrix4f captureBase = editorSceneBase != null ? new Matrix4f(editorSceneBase).invert().mul(baseFrame) : baseFrame;
               Matrix4f captureOrigin = editorSceneBase != null ? new Matrix4f(editorSceneBase).invert().mul(pivotFrame) : pivotFrame;
               Matrix4f captureJoint = editorSceneBase != null ? new Matrix4f(editorSceneBase).invert().mul(joint) : joint;
               PovHandMatrices.captureMob(
                  slot.group, canonicalName, r.rig(), part, slot, captureBase, captureOrigin, captureJoint, merged != null ? merged : new Pose(), evaluatedRot
               );
            }

            Identifier textureId = form.texture.get() != null
               ? new Identifier(((Link)form.texture.get()).source, ((Link)form.texture.get()).path)
               : r.renderer().getTexture(r.dummy());
            RenderLayer layer = RenderLayer.getEntityCutoutNoCull(textureId);
            if (stencil != null) {
               drawPicking(form, slot, part, layer, textureId, matrices, stencil, r);
            } else {
               VertexConsumer buffer = consumers.getBuffer(layer);
               part.render(matrices, buffer, light, OverlayTexture.DEFAULT_UV);
            }
         } finally {
            part.pitch = originalPitch;
            part.yaw = originalYaw;
            part.roll = originalRoll;
            part.pivotX = originalPivotX;
            part.pivotY = originalPivotY;
            part.pivotZ = originalPivotZ;
            part.xScale = originalXScale;
            part.yScale = originalYScale;
            part.zScale = originalZScale;
            part.visible = originalVisible;
            matrices.pop();
         }
      }
   }

   private static void drawPicking(
      MobForm form,
      ArmorSlot slot,
      ModelPart part,
      RenderLayer layer,
      Identifier textureId,
      MatrixStack matrices,
      StencilMap stencil,
      BBSMobHandRenderer.Resolved r
   ) {
      int target = stencil.objectIndex;
      String boneName = r.rig() != null ? r.rig().name(part) : null;
      if (boneName == null || boneName.isEmpty()) {
         boneName = slot.group;
      }

      stencil.addPicking(form, boneName);
      CustomVertexConsumerProvider provider = FormUtilsClient.getProvider();
      CustomVertexConsumerProvider.hijackVertexFormat(l -> {
         if (form.texture.get() != null) {
            BBSModClient.getTextures().bindTexture((Link)form.texture.get());
         } else if (textureId != null) {
            RenderSystem.setShaderTexture(0, textureId);
         }

         ShaderProgram program = BBSShaders.getPickerModelsProgram();
         GlUniform uniform = program.getUniform("Target");
         if (uniform != null) {
            uniform.set(target);
         }

         RenderSystem.setShader(BBSShaders::getPickerModelsProgram);
      });
      provider.setSubstitute(MobPickerVertexConsumer::new);

      try {
         try {
            part.render(matrices, provider.getBuffer(layer), 0, OverlayTexture.DEFAULT_UV);
         } finally {
            provider.setSubstitute(null);
         }

         provider.draw();
      } finally {
         CustomVertexConsumerProvider.clearRunnables();
      }
   }

   public static void setCurrentConsumers(VertexConsumerProvider consumers) {
      currentConsumers = consumers;
   }

   public static VertexConsumerProvider getCurrentConsumers() {
      return currentConsumers;
   }

   public static boolean renderArm(MobFormRenderer mobRenderer, MatrixStack matrices, int light, AbstractClientPlayerEntity player, Hand hand) {
      MobForm form = (MobForm)mobRenderer.getForm();
      if (form == null) {
         return false;
      } else if (!PovHandPlayback.shouldRenderModelHand(hand)) {
         return true;
      } else {
         ArmorSlot slot = BBSMobHandConfig.getSlot(form, hand);
         if (slot != null && slot.group != null && !slot.group.isEmpty()) {
            BBSMobHandRenderer.Resolved r = resolve(form);
            if (r == null) {
               return false;
            } else if (resolvePart(r.rig(), slot.group) == null) {
               return true;
            } else {
               StencilMap stencil = PovHandPicking.isStencilPass() ? PovHandPicking.getStencilMap() : null;
               if (PovHandPicking.isStencilPass() && stencil == null) {
                  return true;
               } else {
                  VertexConsumerProvider consumers = (VertexConsumerProvider)(stencil != null
                     ? null
                     : (currentConsumers != null ? currentConsumers : MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers()));
                  boolean capture = stencil == null && PovHandPlayback.isActive();
                  drawPart(r, form, slot, matrices, consumers, light, stencil, capture, null);
                  if (stencil == null && consumers instanceof Immediate immediate && consumers != currentConsumers) {
                     immediate.draw();
                  }

                  return true;
               }
            }
         } else {
            return true;
         }
      }
   }

   public static void renderInHandEditor(MobFormRenderer mobRenderer, FormRenderingContext context) {
      MobForm form = (MobForm)mobRenderer.getForm();
      if (form != null) {
         MobHandProvider provider = BBSMobHandConfig.get(form);
         if (provider != null) {
            BBSMobHandRenderer.Resolved r = resolve(form);
            if (r != null) {
               CustomVertexConsumerProvider consumers = FormUtilsClient.getProvider();
               StencilMap stencil = context.isPicking() ? context.stencilMap : null;
               int light = context.light > 0 ? context.light : LightmapTextureManager.pack(15, 15);
               Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix());
               Matrix4f editorSceneBase = new Matrix4f(context.stack.peek().getPositionMatrix());

               try {
                  if (stencil == null) {
                     CustomVertexConsumerProvider.hijackVertexFormat(layer -> {
                        if (form.texture.get() != null) {
                           BBSModClient.getTextures().bindTexture((Link)form.texture.get());
                        } else {
                           Identifier textureId = r.renderer().getTexture(r.dummy());
                           if (textureId != null) {
                              RenderSystem.setShaderTexture(0, textureId);
                           }
                        }
                     });
                  }

                  for (Hand hand : new Hand[]{Hand.OFF_HAND, Hand.MAIN_HAND}) {
                     ArmorSlot slot = provider.getSlot(hand);
                     if (slot != null && slot.group != null && !slot.group.isEmpty() && resolvePart(r.rig(), slot.group) != null) {
                        context.stack.push();
                        if (context.world != null) {
                           context.world.push();
                        }

                        try {
                           ModelFormRenderer.applyFirstPersonArm(context.stack, hand == Hand.MAIN_HAND);
                           drawPart(r, form, slot, context.stack, consumers, light, stencil, stencil == null, editorSceneBase);
                        } finally {
                           context.stack.pop();
                           if (context.world != null) {
                              context.world.pop();
                           }
                        }
                     }
                  }

                  if (stencil == null) {
                     consumers.draw();
                  }
               } finally {
                  if (stencil == null) {
                     CustomVertexConsumerProvider.clearRunnables();
                     RenderSystem.getModelViewMatrix().set(modelView);
                     RenderSystem.enableDepthTest();
                     RenderSystem.depthMask(true);
                     RenderSystem.depthFunc(515);
                     RenderSystem.enableBlend();
                     RenderSystem.defaultBlendFunc();
                     RenderSystem.enableCull();
                     MinecraftClient.getInstance().gameRenderer.getLightmapTextureManager().enable();
                     MinecraftClient.getInstance().gameRenderer.getOverlayTexture().setupOverlayColor();
                  }
               }

               if (form.parts != null) {
                  int partIndex = 0;

                  for (BodyPart part : form.parts.getAllTyped()) {
                     if (part.getForm() == null) {
                        partIndex++;
                     } else {
                        context.stack.push();
                        if (context.world != null) {
                           context.world.push();
                        }

                        String bone = (String)part.bone.get();
                        if (bone != null && !bone.isEmpty()) {
                           Matrix4f boneMat = part.filterBoneMatrix(PovHandMatrices.getFull(bone));
                           if (boneMat != null) {
                              MatrixStackUtils.multiply(context.stack, boneMat);
                              if (context.world != null) {
                                 MatrixStackUtils.multiply(context.world, boneMat);
                              }
                           } else {
                              context.stack.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.PI));
                              if (context.world != null) {
                                 context.world.multiply(RotationAxis.POSITIVE_Y.rotation((float) Math.PI));
                              }
                           }
                        } else {
                           context.stack.translate(0.0F, -0.75F, -1.2F);
                           context.stack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
                           if (context.world != null) {
                              context.world.translate(0.0F, -0.75F, -1.2F);
                              context.world.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
                           }
                        }

                        if (mobRenderer instanceof MobFormRendererPovAccess armMixin) {
                           boolean depthTest = GL11.glIsEnabled(2929);
                           boolean depthWrite = GL11.glGetBoolean(2930);
                           int depthFunction = GL11.glGetInteger(2932);

                           try {
                              RenderSystem.enableDepthTest();
                              RenderSystem.depthMask(true);
                              RenderSystem.depthFunc(515);
                              RenderSystem.enableBlend();
                              RenderSystem.defaultBlendFunc();
                              armMixin.bbsPov$renderBodyPartDirect(part, context);
                           } finally {
                              RenderSystem.depthFunc(depthFunction == 519 ? 515 : depthFunction);
                              RenderSystem.depthMask(depthWrite);
                              if (depthTest) {
                                 RenderSystem.enableDepthTest();
                              } else {
                                 RenderSystem.disableDepthTest();
                              }
                           }
                        }

                        MatrixStack attachment = new MatrixStack();
                        attachment.loadIdentity();
                        if (bone != null && !bone.isBlank()) {
                           Matrix4f parent = PovHandMatrices.getFull(bone);
                           if (parent != null) {
                              MatrixStackUtils.multiply(attachment, parent);
                           }
                        } else {
                           attachment.translate(0.0F, -0.75F, -1.2F);
                           attachment.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
                        }

                        label584: {
                           String formPath = FormUtils.getPath(part.getForm());
                           IEntity partEntity = part.getRenderEntity(
                              (IEntity)(context.entity != null ? context.entity : (r.dummy() != null ? new MCEntity(r.dummy()) : null))
                           );
                           Form baseMat = part.getForm();
                           if (baseMat instanceof ModelForm) {
                              ModelForm bodyPartModelForm = (ModelForm)baseMat;
                              FormRenderer var42 = FormUtilsClient.getRenderer(part.getForm());
                              if (var42 instanceof ModelFormRenderer) {
                                 ModelFormRenderer modelRenderer = (ModelFormRenderer)var42;
                                 PovHandMatrices.captureBodyPart(formPath, modelRenderer, partEntity, attachment, (Transform)part.transform.get());
                                 if (partIndex >= 0 && !String.valueOf(partIndex).equals(formPath)) {
                                    PovHandMatrices.captureBodyPart(
                                       String.valueOf(partIndex), modelRenderer, partEntity, attachment, (Transform)part.transform.get()
                                    );
                                 }

                                 if (part.getId() != null && !part.getId().equals(formPath) && !part.getId().equals(String.valueOf(partIndex))) {
                                    PovHandMatrices.captureBodyPart(part.getId(), modelRenderer, partEntity, attachment, (Transform)part.transform.get());
                                 }
                                 break label584;
                              }
                           }

                           Matrix4f baseMatx = new Matrix4f(attachment.peek().getPositionMatrix());
                           PovHandMatrices.captureGenericBodyPart(formPath, baseMatx, (Transform)part.transform.get());
                           if (partIndex >= 0 && !String.valueOf(partIndex).equals(formPath)) {
                              PovHandMatrices.captureGenericBodyPart(String.valueOf(partIndex), baseMatx, (Transform)part.transform.get());
                           }

                           if (part.getId() != null && !part.getId().equals(formPath) && !part.getId().equals(String.valueOf(partIndex))) {
                              PovHandMatrices.captureGenericBodyPart(part.getId(), baseMatx, (Transform)part.transform.get());
                           }
                        }

                        context.stack.pop();
                        if (context.world != null) {
                           context.world.pop();
                        }

                        partIndex++;
                     }
                  }
               }
            }
         }
      }
   }

   public static ModelPart resolvePart(MobRig rig, String name) {
      if (rig != null && name != null && !name.isEmpty()) {
         ModelPart part = rig.part(name);
         if (part != null) {
            return part;
         } else {
            for (String key : rig.getGroupKeysInHierarchyOrder()) {
               if (key.equalsIgnoreCase(name) || key.endsWith("/" + name) || key.endsWith("/" + name.toLowerCase())) {
                  ModelPart candidate = rig.part(key);
                  if (candidate != null) {
                     return candidate;
                  }
               }
            }

            if (name.equals("right_front_leg")) {
               for (String alias : new String[]{"right_middle_front_leg", "leg7", "leg3", "front_right_leg"}) {
                  part = rig.part(alias);
                  if (part != null) {
                     return part;
                  }
               }
            } else if (name.equals("left_front_leg")) {
               for (String aliasx : new String[]{"left_middle_front_leg", "leg8", "leg4", "front_left_leg"}) {
                  part = rig.part(aliasx);
                  if (part != null) {
                     return part;
                  }
               }
            } else if (!name.startsWith("part") && !name.startsWith("upper_body_part") && !name.startsWith("stick")) {
               if (name.equals("right_arm") || name.equals("left_arm")) {
                  part = rig.part("arms");
                  if (part != null) {
                     return part;
                  }
               }
            } else {
               for (String aliasxx : new String[]{"part10", "stick11", "upper_body_part_11", "part9", "stick10", "part0", "stick1"}) {
                  part = rig.part(aliasxx);
                  if (part != null) {
                     return part;
                  }
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static String boneKey(MobForm form, String group) {
      MobRig rig = MobFormRenderer.getRig(form);
      ModelPart part = rig != null && group != null ? resolvePart(rig, group) : null;
      String key = part == null ? null : rig.name(part);
      return key != null && !key.isEmpty() ? key : group;
   }

   public static boolean isSingleArmMob(MobForm form) {
      if (form != null && form.mobID.get() != null) {
         String id = (String)form.mobID.get();
         return id.equals("minecraft:villager")
            || id.equals("minecraft:wandering_trader")
            || id.equals("minecraft:witch")
            || id.equals("villager")
            || id.equals("wandering_trader")
            || id.equals("witch");
      } else {
         return false;
      }
   }

   public static Set<String> handBoneKeys(MobForm form) {
      Set<String> keys = new LinkedHashSet<>();
      MobHandProvider provider = BBSMobHandConfig.get(form);
      if (provider == null) {
         return keys;
      } else {
         for (Hand hand : new Hand[]{Hand.MAIN_HAND, Hand.OFF_HAND}) {
            ArmorSlot slot = provider.getSlot(hand);
            if (slot != null && slot.group != null && !slot.group.isEmpty()) {
               keys.add(boneKey(form, slot.group));
            }
         }

         return keys;
      }
   }

   private static record Resolved(
      LivingEntity dummy, LivingEntityRenderer<LivingEntity, EntityModel<LivingEntity>> renderer, EntityModel<LivingEntity> model, MobRig rig
   ) {
   }
}
