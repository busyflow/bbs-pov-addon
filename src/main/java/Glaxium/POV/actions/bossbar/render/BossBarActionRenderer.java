package Glaxium.POV.actions.bossbar.render;

import Glaxium.POV.actions.PovActionType;
import Glaxium.POV.actions.RecordedPovActions;
import Glaxium.POV.actions.bossbar.BossBarLooks;
import Glaxium.POV.actions.clip.BossBarPovActionClip;
import Glaxium.POV.integration.access.minecraft.BossBarHudPovAccess;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mchorse.bbs_mod.ui.framework.elements.utils.Batcher2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public final class BossBarActionRenderer {
   private static final int WIDTH = 182;
   private static final int HEIGHT = 5;
   private static final int BAR_Y = 12;
   private static final int CUSTOM_WIDTH = 240;
   private static final int CUSTOM_HEIGHT = 32;
   private static final int CUSTOM_SHEET_HEIGHT = 96;
   private static final int CUSTOM_FILL_X = 36;
   private static final int CUSTOM_FILL_WIDTH = 182;
   private static final Identifier BARS_TEXTURE = new Identifier("textures/gui/bars.png");
   private static final Identifier SNOW_GOLEM_TEXTURE = new Identifier("bbs_pov", "textures/gui/bossbar/snow_golem.png");
   private static final Identifier DRUM_MAGE_TEXTURE = new Identifier("bbs_pov", "textures/gui/bossbar/drum_mage.png");
   private static final Identifier MEGA_GOLEM_TEXTURE = new Identifier("bbs_pov", "textures/gui/bossbar/mega_golem.png");
   private static final Identifier ALPHA_URSUS_TEXTURE = new Identifier("bbs_pov", "textures/gui/bossbar/alpha_ursus.png");
   private static final Identifier URSUS_TEXTURE = new Identifier("bbs_pov", "textures/gui/bossbar/ursus.png");

   private BossBarActionRenderer() {
   }

   public static void render(Batcher2D batcher, RecordedPovActions actions, float tick, int width, int height) {
      if (actions != null) {
         List<BossBarPovActionClip> activeClips = actions.getActiveBossBars(tick);
         if (!activeClips.isEmpty()) {
            int baseLayer = PovActionType.BOSS_BARS.seedLayer();
            int maxSlots = 9;

            int nextY = 12;

            for (int i = 0; i < Math.min(maxSlots, activeClips.size()); i++) {
               BossBarPovActionClip clip = activeClips.get(i);
               float local = clip.getLocalTick(tick);
               int slot = Math.max(0, Math.min(8, (Integer)clip.layer.get() - baseLayer));
               if (slot < 0 || slot >= maxSlots) {
                  slot = i;
               }

               String bossType = (String)clip.state.interpolate(local, clip.resolveType());
               boolean isCustom = isCustomType(bossType);
               int y = Math.max(nextY, 12 + slot * 19);
               renderBar(
                  batcher,
                  bossType,
                  (String)clip.name.interpolate(local, "Ender Dragon"),
                  (Float)clip.percent.interpolate(local, 1.0F),
                  (String)clip.color.interpolate(local, "pink"),
                  (String)clip.style.interpolate(local, "progress"),
                  width,
                  y
               );
               nextY = y + (isCustom ? 44 : 19);
            }
         }
      }
   }

   public static void renderLive(Batcher2D batcher, int width, int height) {
      MinecraftClient client = MinecraftClient.getInstance();
      if ((client.inGameHud == null ? null : client.inGameHud.getBossBarHud()) instanceof BossBarHudPovAccess access) {
         Map<UUID, ClientBossBar> bars = access.bbsPov$getBossBars();
         if (bars != null && !bars.isEmpty()) {
            int slot = 0;
            int nextY = 12;

            for (ClientBossBar bar : bars.values()) {
               if (bar != null) {
                  String rawName = bar.getName().getString();
                  String bossType = inferCustomTypeFromName(rawName);
                  int y = nextY;
                  renderBar(
                     batcher, bossType, rawName, bar.getPercent(), BossBarLooks.colorId(bar.getColor()), BossBarLooks.styleId(bar.getStyle()), width, y
                  );
                  nextY = y + (isCustomType(bossType) ? 44 : 19);
                  if (++slot >= 9) {
                     break;
                  }
               }
            }
         }
      }
   }

   private static boolean isCustomType(String bossType) {
      return "snow_golem".equals(bossType)
         || "drum_mage".equals(bossType)
         || "mega_golem".equals(bossType)
         || "alpha_ursus".equals(bossType)
         || "ursus".equals(bossType);
   }

   private static String inferCustomTypeFromName(String name) {
      if (name == null) {
         return null;
      }
      String lower = name.toLowerCase(java.util.Locale.ROOT);
      if (lower.contains("snow golem")) {
         return "snow_golem";
      }
      if (lower.contains("drum mage")) {
         return "drum_mage";
      }
      if (lower.contains("mega golem")) {
         return "mega_golem";
      }
      if (lower.contains("alpha ursus")) {
         return "alpha_ursus";
      }
      if (lower.contains("ursus")) {
         return "ursus";
      }
      return null;
   }

   private static void renderBar(Batcher2D batcher, String bossType, String name, float percent, String color, String style, int screenWidth, int y) {
      if (isCustomType(bossType)) {
         renderCustomBar(batcher, bossType, name, percent, screenWidth, y);
         return;
      }

      int x = screenWidth / 2 - 91;
      int fill = Math.round(MathHelper.clamp(percent, 0.0F, 1.0F) * 182.0F);
      DrawContext context = batcher.getContext();
      batcher.flush();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      int colorIdx = BossBarLooks.colorIndex(color);
      int vBg = colorIdx * 10;
      int vProg = colorIdx * 10 + 5;
      context.drawTexture(BARS_TEXTURE, x, y, 0, vBg, 182, 5);
      if (fill > 0) {
         context.drawTexture(BARS_TEXTURE, x, y, 0, vProg, fill, 5);
      }

      int styleIdx = BossBarLooks.styleIndex(style);
      if (styleIdx > 0) {
         int vNotchBg = 80 + (styleIdx - 1) * 10;
         int vNotchProg = 80 + (styleIdx - 1) * 10 + 5;
         context.drawTexture(BARS_TEXTURE, x, y, 0, vNotchBg, 182, 5);
         if (fill > 0) {
            context.drawTexture(BARS_TEXTURE, x, y, 0, vNotchProg, fill, 5);
         }
      }

      TextRenderer texts = MinecraftClient.getInstance().textRenderer;
      Text title;
      if (name == null || name.isEmpty()) {
         title = Text.empty();
      } else if ("Ender Dragon".equalsIgnoreCase(name)) {
         title = Text.translatable("entity.minecraft.ender_dragon");
      } else if ("Wither".equalsIgnoreCase(name)) {
         title = Text.translatable("entity.minecraft.wither");
      } else if ("Raid".equalsIgnoreCase(name)) {
         title = Text.translatable("event.minecraft.raid");
      } else {
         title = Text.literal(name);
      }

      int textX = screenWidth / 2 - texts.getWidth(title) / 2;
      context.drawTextWithShadow(texts, title, textX, y - 9, 16777215);
      context.draw();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      batcher.flush();
   }

   private static void renderCustomBar(Batcher2D batcher, String bossType, String name, float percent, int screenWidth, int y) {
      Identifier texture = switch (bossType) {
         case "drum_mage" -> DRUM_MAGE_TEXTURE;
         case "mega_golem" -> MEGA_GOLEM_TEXTURE;
         case "alpha_ursus" -> ALPHA_URSUS_TEXTURE;
         case "ursus" -> URSUS_TEXTURE;
         default -> SNOW_GOLEM_TEXTURE;
      };
      int titleColor = switch (bossType) {
         case "drum_mage" -> 0xF2E6C2;
         case "mega_golem" -> 0xC8FFE0;
         case "alpha_ursus" -> 0xB5F6FF;
         case "ursus" -> 0xF0F6FC;
         default -> 0xE8F7FF;
      };
      int x = screenWidth / 2 - CUSTOM_WIDTH / 2;
      int barY = y + 1;
      int fill = Math.round(MathHelper.clamp(percent, 0.0F, 1.0F) * (float)CUSTOM_FILL_WIDTH);

      DrawContext context = batcher.getContext();
      batcher.flush();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

      // Layer 0: ornate frame, boss portrait medallion, empty trough
      context.drawTexture(texture, x, barY, 0.0F, 0.0F, CUSTOM_WIDTH, CUSTOM_HEIGHT, CUSTOM_WIDTH, CUSTOM_SHEET_HEIGHT);
      // Layer 1: health fill bar clipped smoothly by percent
      if (fill > 0) {
         context.drawTexture(texture, x + CUSTOM_FILL_X, barY, (float)CUSTOM_FILL_X, (float)CUSTOM_HEIGHT, fill, CUSTOM_HEIGHT, CUSTOM_WIDTH, CUSTOM_SHEET_HEIGHT);
      }
      // Layer 2: foreground overlay (snow/icicles or mossy vines/notches)
      context.drawTexture(texture, x, barY, 0.0F, (float)(CUSTOM_HEIGHT * 2), CUSTOM_WIDTH, CUSTOM_HEIGHT, CUSTOM_WIDTH, CUSTOM_SHEET_HEIGHT);

      TextRenderer texts = MinecraftClient.getInstance().textRenderer;
      Text title = (name == null || name.isEmpty()) ? Text.empty() : Text.literal(name);
      int textX = screenWidth / 2 - texts.getWidth(title) / 2;
      context.drawTextWithShadow(texts, title, textX, y - 9, titleColor);
      context.draw();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      batcher.flush();
   }
}
