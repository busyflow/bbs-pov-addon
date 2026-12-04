package Glaxium.POV.compat;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

public final class ZoomifyCompat {
   private static final String MOD_ID = "zoomify";
   private static volatile boolean initialized;
   private static volatile boolean available;
   private static Method getZoomDivisorMethod;

   private ZoomifyCompat() {
   }

   public static boolean isLoaded() {
      ensureInitialized();
      return available;
   }

   public static float getZoomDivisor(float tickDelta) {
      if (isLoaded() && getZoomDivisorMethod != null) {
         try {
            if (getZoomDivisorMethod.invoke(null, tickDelta) instanceof Number number) {
               float value = number.floatValue();
               return Float.isFinite(value) && value > 1.0E-4F ? value : 1.0F;
            }
         } catch (Throwable ignored) {
         }

         return 1.0F;
      } else {
         return 1.0F;
      }
   }

   private static void ensureInitialized() {
      if (!initialized) {
         synchronized (ZoomifyCompat.class) {
            if (!initialized) {
               if (FabricLoader.getInstance().isModLoaded(MOD_ID)) {
                  try {
                     Class<?> zoomifyClass = Class.forName("dev.isxander.zoomify.Zoomify");
                     getZoomDivisorMethod = zoomifyClass.getMethod("getZoomDivisor", float.class);
                     available = true;
                  } catch (Throwable ignored) {
                     available = false;
                  }
               }

               initialized = true;
            }
         }
      }
   }
}
