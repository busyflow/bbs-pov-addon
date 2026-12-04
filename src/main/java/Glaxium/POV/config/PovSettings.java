package Glaxium.POV.config;

import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.graphics.texture.Texture;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.settings.SettingsBuilder;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.ui.framework.elements.utils.Batcher2D;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import org.joml.Vector4f;

public final class PovSettings {
   public static BakeToggleAllValue toggleAll;
   public static ValueBoolean bakeHandSwing;
   public static ValueBoolean bakeActions;
   public static ValueBoolean bakeMenu;
   public static ValueBoolean bakeCameraShake;
   public static ValueBoolean bakeBossBars;
   public static ValueBoolean bakeStatusEffects;
   public static ValueBoolean bakeToasts;
   public static ValueBoolean bakeChat;
   public static ValueBoolean bakeScreenEffects;
   public static ValueBoolean bakeParticles;
   public static ValueBoolean sounds;
   public static CursorTextureValue cursorTexture;
   public static CursorCropValue cursorCrop;
   public static ValueFloat cursorDefaultScale;

   private PovSettings() {
   }

   public static void register(SettingsBuilder builder) {
      builder.category("pov", Icons.LOOKING);
      toggleAll = new BakeToggleAllValue("toggle_all");
      builder.register(toggleAll);
      bakeHandSwing = builder.getBoolean("bake_hand_swing", true);
      bakeActions = builder.getBoolean("bake_actions", true);
      bakeMenu = builder.getBoolean("bake_menu", true);
      bakeCameraShake = builder.getBoolean("bake_camera_shake", true);
      bakeBossBars = builder.getBoolean("bake_boss_bars", true);
      bakeStatusEffects = builder.getBoolean("bake_status_effects", true);
      bakeToasts = builder.getBoolean("bake_toasts", true);
      bakeChat = builder.getBoolean("bake_chat", true);
      bakeScreenEffects = builder.getBoolean("bake_screen_effects", true);
      bakeParticles = builder.getBoolean("bake_particles", true);
      sounds = builder.getBoolean("sounds", true);
      cursorTexture = new CursorTextureValue("cursor_texture");
      builder.register(cursorTexture);
      cursorCrop = new CursorCropValue("cursor_crop");
      builder.register(cursorCrop);
      cursorDefaultScale = builder.getFloat("cursor_default_scale", 1.0F, 0.01F, 10.0F);
   }

   public static void setAllBake(boolean enable) {
      if (bakeHandSwing != null) {
         bakeHandSwing.set(enable);
      }

      if (bakeActions != null) {
         bakeActions.set(enable);
      }

      if (bakeMenu != null) {
         bakeMenu.set(enable);
      }

      if (bakeCameraShake != null) {
         bakeCameraShake.set(enable);
      }

      if (bakeBossBars != null) {
         bakeBossBars.set(enable);
      }

      if (bakeStatusEffects != null) {
         bakeStatusEffects.set(enable);
      }

      if (bakeToasts != null) {
         bakeToasts.set(enable);
      }

      if (bakeChat != null) {
         bakeChat.set(enable);
      }

      if (bakeScreenEffects != null) {
         bakeScreenEffects.set(enable);
      }

      if (bakeParticles != null) {
         bakeParticles.set(enable);
      }

      if (sounds != null) {
         sounds.set(enable);
      }
   }

   public static boolean areAllBakeEnabled() {
      return isBakeHandSwing()
         && isBakeGui()
         && isBakeMenu()
         && isBakeCameraShake()
         && isBakeBossBars()
         && isBakeStatusEffects()
         && isBakeToasts()
         && isBakeChat()
         && isBakeScreenEffects()
         && isBakeParticles()
         && isSoundsEnabled();
   }

   public static boolean isBakeHandSwing() {
      return bakeHandSwing != null && (Boolean)bakeHandSwing.get();
   }

   public static boolean isBakeGui() {
      return bakeActions != null && (Boolean)bakeActions.get();
   }

   public static boolean isBakeActions() {
      return isBakeGui();
   }

   public static boolean isBakeCameraShake() {
      return bakeCameraShake != null && (Boolean)bakeCameraShake.get();
   }

   public static boolean isBakeMenu() {
      return bakeMenu != null && (Boolean)bakeMenu.get();
   }

   public static boolean isBakeParticles() {
      return bakeParticles != null && (Boolean)bakeParticles.get();
   }

   public static boolean isSoundsEnabled() {
      return sounds != null && (Boolean)sounds.get();
   }

   public static boolean isBakeBossBars() {
      return bakeBossBars != null && (Boolean)bakeBossBars.get();
   }

   public static boolean isBakeStatusEffects() {
      return bakeStatusEffects != null && (Boolean)bakeStatusEffects.get();
   }

   public static boolean isBakeToasts() {
      return bakeToasts != null && (Boolean)bakeToasts.get();
   }

   public static boolean isBakeChat() {
      return bakeChat != null && (Boolean)bakeChat.get();
   }

   public static boolean isBakeScreenEffects() {
      return bakeScreenEffects != null && (Boolean)bakeScreenEffects.get();
   }

   public static boolean isBakeAnyActions() {
      return isBakeGui()
         || isBakeMenu()
         || isBakeCameraShake()
         || isBakeBossBars()
         || isBakeStatusEffects()
         || isBakeToasts()
         || isBakeChat()
         || isBakeScreenEffects();
   }

   public static float getCursorDefaultScale() {
      return cursorDefaultScale == null ? 1.0F : (Float)cursorDefaultScale.get();
   }

   public static void renderCursor(Batcher2D batcher) {
      Link link = cursorTexture == null ? null : (Link)cursorTexture.get();
      if (link != null) {
         Texture texture = BBSModClient.getTextures().getTexture(link);
         if (texture != null && texture.isValid() && texture.width > 0 && texture.height > 0) {
            Vector4f crop = cursorCrop == null ? null : (Vector4f)cursorCrop.get();
            float left = crop == null ? 0.0F : clampCrop(crop.x, (float)texture.width);
            float top = crop == null ? 0.0F : clampCrop(crop.y, (float)texture.height);
            float right = crop == null ? 0.0F : clampCrop(crop.z, (float)texture.width - left);
            float bottom = crop == null ? 0.0F : clampCrop(crop.w, (float)texture.height - top);
            float width = (float)texture.width - left - right;
            float height = (float)texture.height - top - bottom;
            if (width > 0.0F && height > 0.0F) {
               batcher.texturedBox(texture, -1, 0.0F, 0.0F, width, height, left, top, (float)texture.width - right, (float)texture.height - bottom);
            }

            return;
         }
      }

      batcher.icon(Icons.CURSOR, 0.0F, 0.0F);
   }

   private static float clampCrop(float value, float maximum) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(value, maximum)) : 0.0F;
   }
}
