package Glaxium.POV.actions.bossbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class BossBarTypeEntry {
   private static final Map<String, BossBarTypeEntry> REGISTRY = new LinkedHashMap<>();
   private static final List<BossBarTypeEntry> ALL = new ArrayList<>();
   public final String id;
   public final String name;
   public final String defaultTitle;
   public final String defaultColor;
   public final String defaultStyle;
   public static final BossBarTypeEntry DRAGON = register("dragon", "Ender Dragon", "Ender Dragon", "pink", "progress");
   public static final BossBarTypeEntry WITHER = register("wither", "Wither", "Wither", "purple", "progress");
   public static final BossBarTypeEntry RAID = register("raid", "Raid", "Raid", "red", "notched_10");
   public static final BossBarTypeEntry SNOW_GOLEM = register("snow_golem", "Snow Golem Monster", "Snow Golem Monster", "blue", "progress");
   public static final BossBarTypeEntry DRUM_MAGE = register("drum_mage", "Drum Mage", "Drum Mage", "green", "progress");
   public static final BossBarTypeEntry MEGA_GOLEM = register("mega_golem", "Mega Golem", "Mega Golem", "green", "progress");
   public static final BossBarTypeEntry ALPHA_URSUS = register("alpha_ursus", "Alpha Ursus", "Alpha Ursus", "blue", "progress");
   public static final BossBarTypeEntry URSUS = register("ursus", "Ursus", "Ursus", "white", "progress");

   private BossBarTypeEntry(String id, String name, String defaultTitle, String defaultColor, String defaultStyle) {
      this.id = id;
      this.name = name;
      this.defaultTitle = defaultTitle;
      this.defaultColor = defaultColor;
      this.defaultStyle = defaultStyle;
   }

   private static BossBarTypeEntry register(String id, String name, String defaultTitle, String defaultColor, String defaultStyle) {
      BossBarTypeEntry entry = new BossBarTypeEntry(id, name, defaultTitle, defaultColor, defaultStyle);
      REGISTRY.put(id, entry);
      ALL.add(entry);
      return entry;
   }

   public static List<BossBarTypeEntry> getAll() {
      return Collections.unmodifiableList(ALL);
   }

   public static BossBarTypeEntry findById(String id) {
      return id == null ? null : REGISTRY.get(id);
   }

   public static BossBarTypeEntry next(String currentId) {
      BossBarTypeEntry current = findById(currentId);
      int index = current == null ? -1 : ALL.indexOf(current);
      return ALL.get((index + 1) % ALL.size());
   }

   public ItemStack getIcon() {
      String var1 = this.id;

      return switch (var1) {
         case "wither" -> new ItemStack(Items.WITHER_SKELETON_SKULL);
         case "raid" -> new ItemStack(Items.TOTEM_OF_UNDYING);
         case "snow_golem" -> new ItemStack(Items.CARVED_PUMPKIN);
         case "drum_mage" -> new ItemStack(Items.NOTE_BLOCK);
         case "mega_golem" -> new ItemStack(Items.EMERALD_BLOCK);
         case "alpha_ursus" -> new ItemStack(Items.BLUE_ICE);
         case "ursus" -> new ItemStack(Items.SNOW_BLOCK);
         default -> new ItemStack(Items.DRAGON_HEAD);
      };
   }
}
