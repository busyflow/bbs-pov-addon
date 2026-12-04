package Glaxium.POV.hand.render;

import Glaxium.POV.hand.PovItemPose;
import java.util.HashMap;
import java.util.Map;
import mchorse.bbs_mod.cubic.IModel;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.cubic.RigBone;
import mchorse.bbs_mod.cubic.model.ArmorSlot;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.renderers.ModelFormRenderer;
import mchorse.bbs_mod.forms.renderers.mob.MobRig;
import mchorse.bbs_mod.forms.renderers.utils.MatrixCache;
import mchorse.bbs_mod.forms.renderers.utils.MatrixCacheEntry;
import mchorse.bbs_mod.ui.framework.elements.input.drag.TransformSpace;
import mchorse.bbs_mod.utils.MatrixStackUtils;
import mchorse.bbs_mod.utils.pose.Pose;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import mchorse.bbs_mod.utils.pose.Transform;
import mchorse.bbs_mod.utils.pose.Transform.RotationMode;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class PovHandMatrices {
   private static final Map<String, PovHandMatrices.Entry> BONES = new HashMap<>();
   private static final Map<String, PovHandMatrices.MobEntry> MOB_BONES = new HashMap<>();
   private static final Map<String, PovHandMatrices.ItemEntry> ITEMS = new HashMap<>();
   private static final Map<String, Matrix4f> BODY_PART_BASES = new HashMap<>();
   private static Pose capturedHandPose;

   private PovHandMatrices() {
   }

   public static void clear() {
      BONES.clear();
      MOB_BONES.clear();
      ITEMS.clear();
      BODY_PART_BASES.clear();
      capturedHandPose = null;
   }

   public static void captureItem(String bone, Matrix4f origin, Matrix4f full) {
      if (bone != null && origin != null && full != null) {
         ITEMS.put(bone, new PovHandMatrices.ItemEntry(new Matrix4f(full), new Matrix4f(origin)));
      }
   }

   public static void captureMob(
      String bone,
      String canonicalName,
      MobRig rig,
      ModelPart part,
      ArmorSlot slot,
      Matrix4f baseFrame,
      Matrix4f origin,
      Matrix4f full,
      Pose pose,
      Vector3f evaluatedRotation
   ) {
      if (bone != null && rig != null && part != null && slot != null && baseFrame != null && origin != null && full != null) {
         Pose renderedPose = pose == null ? new Pose() : pose.copy();
         capturedHandPose = renderedPose.copy();
         PovHandMatrices.MobEntry entry = new PovHandMatrices.MobEntry(
            new Matrix4f(baseFrame),
            slot,
            rig,
            part,
            renderedPose,
            new Matrix4f(full),
            new Matrix4f(origin),
            evaluatedRotation == null ? null : new Vector3f(evaluatedRotation)
         );
         MOB_BONES.put(bone, entry);
         if (canonicalName != null && !canonicalName.isEmpty() && !canonicalName.equals(bone)) {
            MOB_BONES.put(canonicalName, entry);
         }

         if (slot.group != null && !slot.group.isEmpty()) {
            MOB_BONES.put(slot.group, entry);
         }

         if (slot.group.equals("right_front_leg") || slot.group.equals("fp_main") || slot.group.contains("right")) {
            MOB_BONES.put("right_arm", entry);
            MOB_BONES.put("main_hand", entry);
         } else if (slot.group.equals("left_front_leg") || slot.group.equals("fp_offhand") || slot.group.contains("left")) {
            MOB_BONES.put("left_arm", entry);
            MOB_BONES.put("off_hand", entry);
         }
      }
   }

   private static PovHandMatrices.Entry getEntry(String bone) {
      if (bone == null) {
         return null;
      } else {
         PovHandMatrices.Entry e = BONES.get(bone);
         if (e != null) {
            return e;
         } else {
            String simple = bone.contains("/") ? bone.substring(bone.lastIndexOf(47) + 1) : bone;
            e = BONES.get(simple);
            if (e != null) {
               return e;
            } else {
               for (Map.Entry<String, PovHandMatrices.Entry> entry : BONES.entrySet()) {
                  if (entry.getKey().equalsIgnoreCase(bone) || entry.getKey().equalsIgnoreCase(simple)) {
                     return entry.getValue();
                  }
               }

               return null;
            }
         }
      }
   }

   private static PovHandMatrices.MobEntry getMobEntry(String bone) {
      if (bone == null) {
         return null;
      } else {
         PovHandMatrices.MobEntry m = MOB_BONES.get(bone);
         if (m != null) {
            return m;
         } else {
            String simple = bone.contains("/") ? bone.substring(bone.lastIndexOf(47) + 1) : bone;
            m = MOB_BONES.get(simple);
            if (m != null) {
               return m;
            } else {
               for (Map.Entry<String, PovHandMatrices.MobEntry> entry : MOB_BONES.entrySet()) {
                  if (entry.getKey().equalsIgnoreCase(bone) || entry.getKey().equalsIgnoreCase(simple)) {
                     return entry.getValue();
                  }
               }

               if (!simple.equals("right_arm") && !simple.contains("right_front") && !simple.contains("fp_main") && !simple.contains("main_hand")) {
                  if (simple.equals("left_arm") || simple.contains("left_front") || simple.contains("fp_offhand") || simple.contains("off_hand")) {
                     for (String alias : new String[]{
                        "left_front_leg", "fp_offhand", "left_arm", "arms", "left_middle_front_leg", "leg8", "leg4", "front_left_leg"
                     }) {
                        m = MOB_BONES.get(alias);
                        if (m != null) {
                           return m;
                        }
                     }
                  }
               } else {
                  for (String aliasx : new String[]{
                     "right_front_leg", "fp_main", "right_arm", "arms", "right_middle_front_leg", "leg7", "leg3", "front_right_leg"
                  }) {
                     m = MOB_BONES.get(aliasx);
                     if (m != null) {
                        return m;
                     }
                  }
               }

               return MOB_BONES.size() == 1 ? MOB_BONES.values().iterator().next() : null;
            }
         }
      }
   }

   public static void putFull(String bone, Matrix4f full) {
      if (bone != null && full != null) {
         ITEMS.put(bone, new PovHandMatrices.ItemEntry(new Matrix4f(full), new Matrix4f(full)));
      }
   }

   public static void putForSpace(String bone, TransformSpace space, Matrix4f matrix) {
      if (bone != null && matrix != null) {
         PovHandMatrices.ItemEntry existing = ITEMS.get(bone);
         Matrix4f origin = existing != null ? existing.origin : new Matrix4f(matrix);
         Matrix4f full = existing != null ? existing.full : new Matrix4f(matrix);
         if (space == TransformSpace.PARENT) {
            origin = new Matrix4f(matrix);
         } else {
            full = new Matrix4f(matrix);
         }

         ITEMS.put(bone, new PovHandMatrices.ItemEntry(full, origin));
      }
   }

   public static void capture(ModelInstance instance, ArmorSlot slot, Matrix4f renderBase, MatrixCache matrices, Pose pose) {
      if (instance != null && slot != null && slot.group != null && renderBase != null && matrices != null) {
         IModel model = instance.getModel();
         if (model != null) {
            Pose renderedPose = pose == null ? new Pose() : pose.copy();
            capturedHandPose = renderedPose.copy();

            for (String groupKey : model.getGroupKeysInHierarchyOrder()) {
               RigBone bone = model.getBone(groupKey);
               if (belongsTo(bone, slot.group)) {
                  MatrixCacheEntry entry = matrices.get(groupKey);
                  if (entry != null && entry.matrix() != null && entry.origin() != null) {
                     BONES.put(
                        groupKey,
                        new PovHandMatrices.Entry(
                           new Matrix4f(renderBase).mul(entry.matrix()),
                           new Matrix4f(renderBase).mul(entry.origin()),
                           instance,
                           new Matrix4f(renderBase),
                           renderedPose.copy(),
                           entry.evaluatedRotation() == null ? null : new Vector3f(entry.evaluatedRotation())
                        )
                     );
                  }
               }
            }
         }
      }
   }

   public static void captureGenericBodyPart(String path, Matrix4f baseMatrix, Transform partTransform) {
      if (path != null && !path.isBlank() && baseMatrix != null) {
         Matrix4f base = new Matrix4f(baseMatrix);
         BODY_PART_BASES.put(path, base);
         Matrix4f full = new Matrix4f(base);
         if (partTransform != null) {
            Matrix4f local = new Matrix4f();
            partTransform.setupMatrix(local);
            full.mul(local);
         }

         ITEMS.put(path, new PovHandMatrices.ItemEntry(full, base));
      }
   }

   public static void captureBodyPart(String path, ModelFormRenderer renderer, IEntity entity, MatrixStack parentAttachment, Transform partTransform) {
      ModelInstance instance = renderer == null ? null : renderer.getModel();
      if (instance != null && instance.getModel() != null && parentAttachment != null && path != null && !path.isBlank()) {
         Matrix4f baseMatrix = new Matrix4f(parentAttachment.peek().getPositionMatrix());
         BODY_PART_BASES.put(path, baseMatrix);
         MatrixStack renderStack = new MatrixStack();
         renderStack.peek().getPositionMatrix().set(baseMatrix);
         if (partTransform != null) {
            MatrixStackUtils.applyTransform(renderStack, partTransform);
         }

         MatrixCache rendered = new MatrixCache();
         renderer.collectMatrices(entity, renderStack, rendered, "", 0.0F);
         MatrixCacheEntry root = rendered.get("");
         if (root != null && root.matrix() != null) {
            PovHandMatrices.ItemEntry itemEntry = new PovHandMatrices.ItemEntry(new Matrix4f(root.matrix()), baseMatrix);
            ITEMS.put(path, itemEntry);
         }

         MatrixCache local = new MatrixCache();
         instance.captureMatrices(local);
         Pose pose = renderer.getPose();
         Pose capturedPose = pose == null ? new Pose() : pose.copy();

         for (String bone : local.keySet()) {
            MatrixCacheEntry worldEntry = rendered.get(bone);
            MatrixCacheEntry localEntry = local.get(bone);
            if (worldEntry.matrix() != null && worldEntry.origin() != null && localEntry.matrix() != null) {
               Matrix4f renderBase = new Matrix4f(worldEntry.matrix()).mul(new Matrix4f(localEntry.matrix()).invert());
               PovHandMatrices.Entry entry = new PovHandMatrices.Entry(
                  new Matrix4f(worldEntry.matrix()),
                  new Matrix4f(worldEntry.origin()),
                  instance,
                  renderBase,
                  capturedPose.copy(),
                  worldEntry.evaluatedRotation() == null ? null : new Vector3f(worldEntry.evaluatedRotation())
               );
               BONES.put(path + "/" + bone, entry);
            }
         }
      }
   }

   private static boolean belongsTo(RigBone bone, String root) {
      for (RigBone current = bone; current != null; current = current.getParentBone()) {
         if (root.equals(current.getBoneName())) {
            return true;
         }
      }

      return false;
   }

   public static Matrix4f getFull(String bone) {
      PovHandMatrices.Entry entry = getEntry(bone);
      PovHandMatrices.MobEntry mob = getMobEntry(bone);
      PovHandMatrices.ItemEntry item = ITEMS.get(bone);
      if (entry != null) {
         return new Matrix4f(entry.full);
      } else if (mob != null) {
         return new Matrix4f(mob.full);
      } else {
         return item == null ? null : new Matrix4f(item.full);
      }
   }

   public static Matrix4f getOrigin(String bone) {
      PovHandMatrices.Entry entry = getEntry(bone);
      PovHandMatrices.MobEntry mob = getMobEntry(bone);
      PovHandMatrices.ItemEntry item = ITEMS.get(bone);
      if (entry != null) {
         return new Matrix4f(entry.origin);
      } else if (mob != null) {
         return new Matrix4f(mob.origin);
      } else {
         return item == null ? null : new Matrix4f(item.origin);
      }
   }

   public static Pose getCapturedPose() {
      return capturedHandPose == null ? null : capturedHandPose.copy();
   }

   public static Matrix4f getForSpace(String bone, TransformSpace space) {
      PovHandMatrices.Entry entry = getEntry(bone);
      PovHandMatrices.MobEntry mob = getMobEntry(bone);
      if (entry != null) {
         if (space == TransformSpace.PARENT) {
            return new Matrix4f(entry.origin);
         } else {
            Matrix4f result = new Matrix4f(entry.full);
            if (space == TransformSpace.GLOBAL) {
               replaceBasis(result, entry.renderBase);
            } else if (space == TransformSpace.VIEW || space == TransformSpace.WORLD) {
               Vector3f position = result.getTranslation(new Vector3f());
               result.identity().setTranslation(position);
            }

            return MatrixStackUtils.stripScale(result);
         }
      } else if (mob != null) {
         if (space == TransformSpace.PARENT) {
            return new Matrix4f(mob.baseFrame);
         } else {
            Matrix4f result = new Matrix4f(mob.full);
            if (space == TransformSpace.GLOBAL) {
               replaceBasis(result, mob.baseFrame);
            } else if (space == TransformSpace.VIEW || space == TransformSpace.WORLD) {
               Vector3f position = result.getTranslation(new Vector3f());
               result.identity().setTranslation(position);
            }

            return MatrixStackUtils.stripScale(result);
         }
      } else {
         return getItemForSpace(bone, space);
      }
   }

   private static Matrix4f getItemForSpace(String bone, TransformSpace space) {
      PovHandMatrices.ItemEntry item = ITEMS.get(bone);
      if (item == null) {
         return null;
      } else {
         Matrix4f result = space == TransformSpace.PARENT
            ? (BODY_PART_BASES.containsKey(bone) ? new Matrix4f((Matrix4fc)BODY_PART_BASES.get(bone)) : new Matrix4f(item.origin))
            : new Matrix4f(item.full);
         if (space == TransformSpace.GLOBAL) {
            Matrix4f base = BODY_PART_BASES.get(bone);
            if (base != null) {
               replaceBasis(result, base);
            } else {
               Vector3f position = result.getTranslation(new Vector3f());
               result.identity().setTranslation(position);
            }
         } else if (space == TransformSpace.VIEW || space == TransformSpace.WORLD) {
            Vector3f position = result.getTranslation(new Vector3f());
            result.identity().setTranslation(position);
         }

         return MatrixStackUtils.stripScale(result);
      }
   }

   public static Matrix3f getBasisForSpace(String bone, TransformSpace space) {
      Matrix4f matrix = getForSpace(bone, space);
      return matrix == null ? null : basis(matrix);
   }

   public static Matrix3f getGlobalBasis(String bone) {
      PovHandMatrices.Entry entry = getEntry(bone);
      PovHandMatrices.MobEntry mob = getMobEntry(bone);
      if (entry != null) {
         return basis(entry.renderBase);
      } else if (mob != null) {
         return basis(mob.baseFrame);
      } else if (ITEMS.containsKey(bone)) {
         Matrix4f base = BODY_PART_BASES.get(bone);
         return base != null ? basis(base) : new Matrix3f();
      } else {
         return null;
      }
   }

   public static Vector3f getAdditiveRotationBase(String bone, Transform editedTrack) {
      PovHandMatrices.Entry entry = getEntry(bone);
      PovHandMatrices.MobEntry mob = getMobEntry(bone);
      Vector3f evaluatedRot = entry != null ? entry.evaluatedRotation : (mob != null ? mob.evaluatedRotation : null);
      if (evaluatedRot != null && editedTrack instanceof PoseTransform poseTrack && poseTrack.rotationMode != RotationMode.QUATERNION && poseTrack.fix == 0.0F) {
         return new Vector3f(evaluatedRot).sub(poseTrack.rotate);
      }

      return null;
   }

   private static void replaceBasis(Matrix4f target, Matrix4f source) {
      Vector3f position = target.getTranslation(new Vector3f());
      Matrix3f rotation = basis(source);
      target.set(rotation).setTranslation(position);
   }

   private static Matrix3f basis(Matrix4f matrix) {
      return MatrixStackUtils.stripScale(new Matrix4f(matrix)).get3x3(new Matrix3f());
   }

   public static synchronized Matrix4f evaluateFull(String bone, Transform baseline, Transform edited) {
      PovHandMatrices.Entry context = getEntry(bone);
      PovHandMatrices.MobEntry mob = getMobEntry(bone);
      PovHandMatrices.ItemEntry item = ITEMS.get(bone);
      if (mob != null && baseline != null && edited != null) {
         Pose working = mob.baseMergedPose.copy();
         String modelBone = mob.rig.name(mob.part);
         if (modelBone == null || modelBone.isEmpty()) {
            modelBone = mob.slot.group;
         }

         PoseTransform transform = working.transforms.computeIfAbsent(modelBone, ignored -> new PoseTransform());
         transform.translate
            .add(edited.translate.x - baseline.translate.x, edited.translate.y - baseline.translate.y, edited.translate.z - baseline.translate.z);
         Transform rotationDelta = new Transform();
         rotationDelta.setModeQuaternion();
         rotationDelta.quat.set(baseline.createRotation()).invert().mul(edited.createRotation());
         transform.addRotation(rotationDelta);
         transform.scale.mul(ratio(edited.scale.x, baseline.scale.x), ratio(edited.scale.y, baseline.scale.y), ratio(edited.scale.z, baseline.scale.z));
         float pitch = 0.0F;
         float yaw = 0.0F;
         float roll = 0.0F;
         float pivotX = mob.part.pivotX;
         float pivotY = mob.part.pivotY;
         float pivotZ = mob.part.pivotZ;
         float scaleX = mob.part.xScale;
         float scaleY = mob.part.yScale;
         float scaleZ = mob.part.zScale;
         PoseTransform evaluatedPt = mob.rig.resolve(working, modelBone);
         if (evaluatedPt != null) {
            Vector3f rotation = evaluatedPt.getEulerRotation(new Vector3f());
            pitch += rotation.x;
            yaw += rotation.y;
            roll += rotation.z;
            pivotX += evaluatedPt.translate.x;
            pivotY += evaluatedPt.translate.y;
            pivotZ += evaluatedPt.translate.z;
            scaleX += evaluatedPt.scale.x - 1.0F;
            scaleY += evaluatedPt.scale.y - 1.0F;
            scaleZ += evaluatedPt.scale.z - 1.0F;
         }

         MatrixStack stack = new MatrixStack();
         MatrixStackUtils.multiply(stack, mob.baseFrame);
         stack.translate(pivotX / 16.0F, pivotY / 16.0F, pivotZ / 16.0F);
         if (roll != 0.0F) {
            stack.multiply(RotationAxis.POSITIVE_Z.rotation(roll));
         }

         if (yaw != 0.0F) {
            stack.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
         }

         if (pitch != 0.0F) {
            stack.multiply(RotationAxis.POSITIVE_X.rotation(pitch));
         }

         if (scaleX != 1.0F || scaleY != 1.0F || scaleZ != 1.0F) {
            stack.scale(scaleX, scaleY, scaleZ);
         }

         return MatrixStackUtils.stripScale(new Matrix4f(stack.peek().getPositionMatrix()));
      } else {
         Matrix4f attachment = BODY_PART_BASES.get(bone);
         if (attachment != null && edited != null && context == null) {
            MatrixStack stackx = new MatrixStack();
            MatrixStackUtils.multiply(stackx, attachment);
            MatrixStackUtils.applyTransform(stackx, edited);
            return MatrixStackUtils.stripScale(new Matrix4f(stackx.peek().getPositionMatrix()));
         } else if (context == null && item != null && edited != null) {
            return MatrixStackUtils.stripScale(new Matrix4f(item.origin).mul(PovItemPose.createMatrix(edited)));
         } else {
            ModelInstance instance = context == null ? null : context.instance;
            Matrix4f renderBase = context == null ? null : context.renderBase;
            Pose pose = context == null ? null : context.pose;
            if (bone != null && baseline != null && edited != null && instance != null && instance.getModel() != null && renderBase != null && pose != null) {
               IModel model = instance.getModel();
               String modelBonex = bone.contains("/") ? bone.substring(bone.lastIndexOf(47) + 1) : bone;
               Pose workingx = pose.copy();
               PoseTransform transformx = workingx.transforms.computeIfAbsent(modelBonex, ignored -> new PoseTransform());
               transformx.translate
                  .add(edited.translate.x - baseline.translate.x, edited.translate.y - baseline.translate.y, edited.translate.z - baseline.translate.z);
               Transform rotationDeltax = new Transform();
               rotationDeltax.setModeQuaternion();
               rotationDeltax.quat.set(baseline.createRotation()).invert().mul(edited.createRotation());
               transformx.addRotation(rotationDeltax);
               transformx.scale.mul(ratio(edited.scale.x, baseline.scale.x), ratio(edited.scale.y, baseline.scale.y), ratio(edited.scale.z, baseline.scale.z));

               Matrix4f scaleYx;
               try {
                  model.resetPose();
                  model.applyPose(workingx);
                  MatrixCache matrices = new MatrixCache();
                  instance.captureMatrices(matrices);
                  MatrixCacheEntry entry = matrices.get(modelBonex);
                  if (entry != null && entry.matrix() != null) {
                     return MatrixStackUtils.stripScale(new Matrix4f(renderBase).mul(entry.matrix()));
                  }

                  scaleYx = getFull(bone);
               } finally {
                  model.resetPose();
                  model.applyPose(pose);
               }

               return scaleYx;
            } else {
               return getFull(bone);
            }
         }
      }
   }

   private static float ratio(float value, float baseline) {
      return Math.abs(baseline) < 1.0E-6F ? 1.0F : value / baseline;
   }

   private static record Entry(Matrix4f full, Matrix4f origin, ModelInstance instance, Matrix4f renderBase, Pose pose, Vector3f evaluatedRotation) {
   }

   private static record ItemEntry(Matrix4f full, Matrix4f origin) {
   }

   private static record MobEntry(
      Matrix4f baseFrame, ArmorSlot slot, MobRig rig, ModelPart part, Pose baseMergedPose, Matrix4f full, Matrix4f origin, Vector3f evaluatedRotation
   ) {
   }
}
