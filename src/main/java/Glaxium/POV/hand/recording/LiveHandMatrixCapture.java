package Glaxium.POV.hand.recording;

import Glaxium.POV.hand.playback.PovHandPlayback;
import Glaxium.POV.recording.PovRecordingSession;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.joml.Matrix4f;

public final class LiveHandMatrixCapture {
   private static final Transform liveRightTransform = new Transform();
   private static final Transform liveLeftTransform = new Transform();
   private static final Transform liveRightItemTransform = new Transform();
   private static final Transform liveLeftItemTransform = new Transform();
   private static boolean hasCapturedArm;
   private static boolean hasCapturedRightArm;
   private static boolean hasCapturedLeftArm;
   private static boolean hasCapturedItem;
   private static final Matrix4f REST_ITEM_RIGHT = computeItemRest(Arm.RIGHT);
   private static final Matrix4f REST_ITEM_LEFT = computeItemRest(Arm.LEFT);
   private static final Matrix4f REST_ITEM_RIGHT_INV = new Matrix4f(REST_ITEM_RIGHT).invert();
   private static final Matrix4f REST_ITEM_LEFT_INV = new Matrix4f(REST_ITEM_LEFT).invert();

   private LiveHandMatrixCapture() {
   }

   private static Matrix4f computeItemRest(Arm arm) {
      MatrixStack stack = new MatrixStack();
      int i = arm == Arm.RIGHT ? 1 : -1;
      stack.translate((float)i * 0.56F, -0.52F, -0.72F);
      return new Matrix4f(stack.peek().getPositionMatrix());
   }

   public static boolean isRecording() {
      return PovRecordingSession.getCurrent() != null && !PovHandPlayback.isActive();
   }

   public static void onStartTick() {
      hasCapturedArm = false;
      hasCapturedRightArm = false;
      hasCapturedLeftArm = false;
      hasCapturedItem = false;
   }

   public static void captureItemRender(boolean leftHanded, Matrix4f currentMatrix) {
      if (isRecording() && currentMatrix != null) {
         Matrix4f invRest = leftHanded ? REST_ITEM_LEFT_INV : REST_ITEM_RIGHT_INV;
         Matrix4f diff = new Matrix4f(currentMatrix).mul(invRest);
         Transform dest = leftHanded ? liveLeftItemTransform : liveRightItemTransform;
         decompose(diff, dest);
         hasCapturedItem = true;
      }
   }

   public static void captureArmRender(Arm arm, Matrix4f currentMatrix) {
      if (isRecording() && currentMatrix != null) {
         if (arm == Arm.RIGHT) {
            hasCapturedRightArm = true;
         } else {
            hasCapturedLeftArm = true;
         }

         Transform dest = arm == Arm.LEFT ? liveLeftTransform : liveRightTransform;
         decompose(currentMatrix, dest);
         hasCapturedArm = true;
      }
   }

   public static boolean hasCaptured() {
      return hasCapturedArm || hasCapturedItem;
   }

   public static boolean hasCapturedArm() {
      return hasCapturedArm;
   }

   public static boolean hasCapturedArm(Arm arm) {
      return arm == Arm.RIGHT ? hasCapturedRightArm : hasCapturedLeftArm;
   }

   public static boolean hasCapturedItem() {
      return hasCapturedItem;
   }

   public static Transform getRightTransform() {
      return liveRightTransform;
   }

   public static Transform getLeftTransform() {
      return liveLeftTransform;
   }

   public static Transform getRightItemTransform() {
      return liveRightItemTransform;
   }

   public static Transform getLeftItemTransform() {
      return liveLeftItemTransform;
   }

   public static void decompose(Matrix4f m, Transform dest) {
      if (m != null && dest != null) {
         float tx = m.m30();
         float ty = m.m31();
         float tz = m.m32();
         float sx = (float)Math.sqrt((double)(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02()));
         float sy = (float)Math.sqrt((double)(m.m10() * m.m10() + m.m11() * m.m11() + m.m12() * m.m12()));
         float sz = (float)Math.sqrt((double)(m.m20() * m.m20() + m.m21() * m.m21() + m.m22() * m.m22()));
         float det = m.m00() * (m.m11() * m.m22() - m.m12() * m.m21())
            - m.m01() * (m.m10() * m.m22() - m.m12() * m.m20())
            + m.m02() * (m.m10() * m.m21() - m.m11() * m.m20());
         if (det < 0.0F) {
            sx = -sx;
         }

         float r00 = Math.abs(sx) > 1.0E-5F ? m.m00() / sx : 1.0F;
         if (Math.abs(sx) > 1.0E-5F) {
            float var10000 = m.m01() / sx;
         } else {
            float var22 = 0.0F;
         }

         if (Math.abs(sx) > 1.0E-5F) {
            float var23 = m.m02() / sx;
         } else {
            float var24 = 0.0F;
         }

         float r10 = Math.abs(sy) > 1.0E-5F ? m.m10() / sy : 0.0F;
         float r11 = Math.abs(sy) > 1.0E-5F ? m.m11() / sy : 1.0F;
         float r12 = Math.abs(sy) > 1.0E-5F ? m.m12() / sy : 0.0F;
         float r20 = Math.abs(sz) > 1.0E-5F ? m.m20() / sz : 0.0F;
         float r21 = Math.abs(sz) > 1.0E-5F ? m.m21() / sz : 0.0F;
         float r22 = Math.abs(sz) > 1.0E-5F ? m.m22() / sz : 1.0F;
         float clampedR20 = Math.max(-1.0F, Math.min(1.0F, -r20));
         float ry = (float)Math.asin((double)clampedR20);
         float rx;
         float rz;
         if (Math.abs(r20) < 0.9999F) {
            rx = (float)Math.atan2((double)r21, (double)r22);
            rz = (float)Math.atan2((double)r10, (double)r00);
         } else {
            rx = (float)Math.atan2((double)(-r12), (double)r11);
            rz = 0.0F;
         }

         dest.translate.set(tx, ty, tz);
         dest.rotate.set(rx, ry, rz);
         dest.scale.set(sx, sy, sz);
      }
   }
}
