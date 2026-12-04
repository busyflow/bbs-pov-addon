package Glaxium.POV.utils;

import Glaxium.POV.actions.RecordedPovActions;
import Glaxium.POV.actions.clip.PovActionClip;
import Glaxium.POV.hand.RecordedHandData;
import Glaxium.POV.hud.RecordedHudData;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import mchorse.bbs_mod.utils.clips.Clip;
import mchorse.bbs_mod.utils.interps.Interpolations;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import mchorse.bbs_mod.utils.pose.Transform;

public final class PovKeyframeCompressor {
   private static final double EPSILON = 1.0E-4;
   private static final double INTEGER_EPSILON = 0.001;
   private static final Set<String> LINEAR_CHANNEL_IDS = Set.of("hotbar_air", "hotbar_experience");

   private PovKeyframeCompressor() {
   }

   public static boolean isLinearChannel(KeyframeChannel<?> channel) {
      if (channel == null) {
         return false;
      } else {
         String id = channel.getId();
         return id == null ? false : LINEAR_CHANNEL_IDS.contains(id);
      }
   }

   public static void makeLinear(KeyframeChannel<?> channel) {
      if (channel != null) {
         for (Keyframe<?> kf : channel.getKeyframes()) {
            if (kf.getInterpolation().getInterp() != Interpolations.LINEAR) {
               kf.getInterpolation().setInterp(Interpolations.LINEAR);
            }
         }
      }
   }

   public static void makeConstant(KeyframeChannel<?> channel) {
      if (channel != null) {
         for (Keyframe<?> kf : channel.getKeyframes()) {
            kf.getInterpolation().setInterp(Interpolations.CONST);
         }
      }
   }

   public static void compressReplayPov(ReplayKeyframesPovAccess access) {
      if (access != null) {
         compressHud(access.bbsPov$getHud());
         compressHand(access.bbsPov$getHand());
         compressActions(access.bbsPov$getActions());
      }
   }

   public static void compressHud(RecordedHudData hud) {
      if (hud != null) {
         for (KeyframeChannel<?> channel : hud.getOwnedChannels()) {
            compressChannel(channel);
         }

         compressChannel(hud.cursorLayout);
         compressChannel(hud.cursorVisible);
         compressChannel(hud.cursorItem);
      }
   }

   public static void compressHand(RecordedHandData hand) {
      if (hand != null) {
         for (KeyframeChannel<?> channel : hand.getOwnedChannels()) {
            compressChannel(channel);
         }
      }
   }

   public static void compressActions(RecordedPovActions actions) {
      if (actions != null) {
         for (Clip clip : actions.get()) {
            if (clip instanceof PovActionClip povClip) {
               compressActionClip(povClip);
            }
         }
      }
   }

   public static void compressActionClip(PovActionClip clip) {
      if (clip != null) {
         for (KeyframeChannel<?> channel : clip.getChannels()) {
            compressChannel(channel);
         }
      }
   }

   public static void compressAll(Collection<KeyframeChannel<?>> channels) {
      if (channels != null) {
         for (KeyframeChannel<?> channel : channels) {
            compressChannel(channel);
         }
      }
   }

   public static void compressAll(KeyframeChannel<?>... channels) {
      if (channels != null) {
         for (KeyframeChannel<?> channel : channels) {
            compressChannel(channel);
         }
      }
   }

   public static void compressChannel(KeyframeChannel<?> channel) {
      if (channel != null && channel.getKeyframes() != null) {
         if (isLinearChannel(channel)) {
            makeLinear(channel);
            if (channel.getKeyframes().size() > 2) {
               List list = channel.getKeyframes();
               int n = list.size();
               Object sample = ((Keyframe)list.get(0)).getValue();
               BitSet retained = new BitSet(n);
               retained.set(0);
               retained.set(n - 1);
               if (sample instanceof Integer) {
                  compressNumeric(list, retained, 0.001, k -> ((Number)k.getValue()).doubleValue());
               } else if (sample instanceof Float || sample instanceof Double) {
                  compressNumeric(list, retained, 1.0E-4, k -> ((Number)k.getValue()).doubleValue());
               } else if (sample instanceof Transform) {
                  compressTransform(list, retained, 1.0E-4);
               }

               for (int i = n - 1; i >= 0; i--) {
                  if (!retained.get(i)) {
                     channel.remove(i);
                  }
               }
            }
         }
      }
   }

   private static void compressNumeric(List list, BitSet retained, double eps, PovKeyframeCompressor.ValueExtractor extractor) {
      int n = list.size();
      int i = 0;

      while (i < n - 1) {
         int j = i + 1;

         while (j + 1 < n) {
            int candidate = j + 1;
            if (!isSegmentLinear(list, i, candidate, eps, extractor)) {
               break;
            }

            j = candidate;
         }

         retained.set(j);
         i = j;
      }
   }

   private static boolean isSegmentLinear(List list, int i, int j, double eps, PovKeyframeCompressor.ValueExtractor extractor) {
      Keyframe<?> ki = (Keyframe<?>)list.get(i);
      Keyframe<?> kj = (Keyframe<?>)list.get(j);
      float ti = ki.getTick();
      float tj = kj.getTick();
      float dt = tj - ti;
      if (Math.abs(dt) < 1.0E-5F) {
         double vi = extractor.get(ki);

         for (int k = i + 1; k < j; k++) {
            double vk = extractor.get((Keyframe<?>)list.get(k));
            if (Math.abs(vk - vi) > eps) {
               return false;
            }
         }

         return true;
      } else {
         double vi = extractor.get(ki);
         double vj = extractor.get(kj);
         double dv = vj - vi;

         for (int kx = i + 1; kx < j; kx++) {
            Keyframe<?> kk = (Keyframe<?>)list.get(kx);
            float tk = kk.getTick();
            double alpha = (double)((tk - ti) / dt);
            double expected = vi + alpha * dv;
            double actual = extractor.get(kk);
            if (Math.abs(actual - expected) > eps) {
               return false;
            }
         }

         return true;
      }
   }

   private static void compressTransform(List list, BitSet retained, double eps) {
      int n = list.size();
      int i = 0;

      while (i < n - 1) {
         int j = i + 1;

         while (j + 1 < n) {
            int candidate = j + 1;
            if (!isTransformSegmentLinear(list, i, candidate, eps)) {
               break;
            }

            j = candidate;
         }

         retained.set(j);
         i = j;
      }
   }

   private static boolean isTransformSegmentLinear(List list, int i, int j, double eps) {
      Keyframe<?> ki = (Keyframe<?>)list.get(i);
      Keyframe<?> kj = (Keyframe<?>)list.get(j);
      float ti = ki.getTick();
      float tj = kj.getTick();
      float dt = tj - ti;
      Transform tiVal = (Transform)ki.getValue();
      Transform tjVal = (Transform)kj.getValue();
      if (tiVal != null && tjVal != null) {
         if (Math.abs(dt) < 1.0E-5F) {
            return false;
         } else {
            for (int k = i + 1; k < j; k++) {
               Keyframe<?> kk = (Keyframe<?>)list.get(k);
               Transform tkVal = (Transform)kk.getValue();
               if (tkVal == null) {
                  return false;
               }

               double alpha = (double)((kk.getTick() - ti) / dt);
               if (!isLerpMatch((double)tiVal.translate.x, (double)tjVal.translate.x, (double)tkVal.translate.x, alpha, eps)) {
                  return false;
               }

               if (!isLerpMatch((double)tiVal.translate.y, (double)tjVal.translate.y, (double)tkVal.translate.y, alpha, eps)) {
                  return false;
               }

               if (!isLerpMatch((double)tiVal.translate.z, (double)tjVal.translate.z, (double)tkVal.translate.z, alpha, eps)) {
                  return false;
               }

               if (!isLerpMatch((double)tiVal.rotate.x, (double)tjVal.rotate.x, (double)tkVal.rotate.x, alpha, eps)) {
                  return false;
               }

               if (!isLerpMatch((double)tiVal.rotate.y, (double)tjVal.rotate.y, (double)tkVal.rotate.y, alpha, eps)) {
                  return false;
               }

               if (!isLerpMatch((double)tiVal.rotate.z, (double)tjVal.rotate.z, (double)tkVal.rotate.z, alpha, eps)) {
                  return false;
               }

               if (!isLerpMatch((double)tiVal.scale.x, (double)tjVal.scale.x, (double)tkVal.scale.x, alpha, eps)) {
                  return false;
               }

               if (!isLerpMatch((double)tiVal.scale.y, (double)tjVal.scale.y, (double)tkVal.scale.y, alpha, eps)) {
                  return false;
               }

               if (!isLerpMatch((double)tiVal.scale.z, (double)tjVal.scale.z, (double)tkVal.scale.z, alpha, eps)) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean isLerpMatch(double start, double end, double actual, double alpha, double eps) {
      double expected = start + alpha * (end - start);
      return Math.abs(actual - expected) <= eps;
   }

   @FunctionalInterface
   private interface ValueExtractor {
      double get(Keyframe<?> var1);
   }
}
