package Glaxium.POV.actions.gui;

import java.lang.reflect.Method;
import java.util.List;
import net.fabricmc.fabric.impl.itemgroup.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.item.ItemGroup.Row;
import net.minecraft.item.ItemGroup.Type;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.math.MathHelper;

public final class CreativeInventoryTabs {
   private static Boolean isForgeCache = null;

   private CreativeInventoryTabs() {
   }

   public static boolean isForge() {
      if (isForgeCache != null) {
         return isForgeCache;
      } else if (Boolean.getBoolean("bbs_pov.force_forge")) {
         isForgeCache = true;
         return true;
      } else {
         try {
            if (FabricLoader.getInstance().isModLoaded("connector")
               || FabricLoader.getInstance().isModLoaded("connectormod")
               || FabricLoader.getInstance().isModLoaded("forge")
               || FabricLoader.getInstance().isModLoaded("neoforge")) {
               isForgeCache = true;
               return true;
            }
         } catch (Throwable var4) {
         }

         try {
            Class.forName("net.neoforged.fml.loading.FMLLoader");
            isForgeCache = true;
            return true;
         } catch (Throwable var3) {
            try {
               Class.forName("net.minecraftforge.fml.loading.FMLLoader");
               isForgeCache = true;
               return true;
            } catch (Throwable var2) {
               try {
                  Class.forName("net.minecraftforge.common.MinecraftForge");
                  isForgeCache = true;
                  return true;
               } catch (Throwable var1) {
                  isForgeCache = false;
                  return false;
               }
            }
         }
      }
   }

   public static boolean isCommonGroup(ItemGroup group) {
      if (group == null) {
         return false;
      } else {
         Type type = group.getType();
         return type == Type.SEARCH || type == Type.INVENTORY || type == Type.HOTBAR;
      }
   }

   public static boolean isVanillaGroup(ItemGroup group) {
      if (group == null) {
         return false;
      } else if (isCommonGroup(group)) {
         return true;
      } else {
         if (group.getDisplayName() != null && group.getDisplayName().getContent() instanceof TranslatableTextContent trans) {
            String key = trans.getKey();
            if (key != null && key.startsWith("itemGroup.") && !key.contains(":") && !key.startsWith("itemGroup.bbs")) {
               return true;
            }
         }

         return false;
      }
   }

   public static List<ItemGroup> groups() {
      return ItemGroups.getGroupsToDisplay().stream().filter(group -> !group.getIcon().isOf(Items.COMMAND_BLOCK)).toList();
   }

   private static int getFabricPage(ItemGroup group) {
      if (group == null) {
         return 0;
      } else if (group instanceof FabricItemGroup fig) {
         return fig.getPage();
      } else {
         try {
            Method m = group.getClass().getMethod("getPage");
            if (m.invoke(group) instanceof Integer i) {
               return i;
            }
         } catch (Throwable var5) {
         }

         try {
            Method m = group.getClass().getMethod("fabric_getPage");
            if (m.invoke(group) instanceof Integer i) {
               return i;
            }
         } catch (Throwable var4) {
         }

         return 0;
      }
   }

   public static int page(ItemGroup group, int currentPage) {
      if (isForge()) {
         if (isCommonGroup(group)) {
            return currentPage;
         } else if (isVanillaGroup(group)) {
            return 0;
         } else {
            List<ItemGroup> moddedGroups = groups()
               .stream()
               .filter(g -> !isVanillaGroup(g) && g.getType() != Type.SEARCH && g.getType() != Type.INVENTORY)
               .toList();
            int idx = moddedGroups.indexOf(group);
            return idx >= 0 ? 1 + idx / 10 : 0;
         }
      } else {
         return isCommonGroup(group) ? currentPage : getFabricPage(group);
      }
   }

   public static boolean visibleOnPage(ItemGroup group, int page) {
      if (isForge()) {
         if (isCommonGroup(group)) {
            return true;
         } else {
            return page == 0 ? isVanillaGroup(group) : page(group, page) == page;
         }
      } else {
         return isCommonGroup(group) || page(group, page) == page;
      }
   }

   public static int maxPage() {
      if (isForge()) {
         List<ItemGroup> moddedGroups = groups()
            .stream()
            .filter(g -> !isVanillaGroup(g) && g.getType() != Type.SEARCH && g.getType() != Type.INVENTORY)
            .toList();
         return moddedGroups.isEmpty() ? 0 : 1 + (moddedGroups.size() - 1) / 10;
      } else {
         int max = 0;
         int nonCommon = 0;

         for (ItemGroup group : groups()) {
            if (!isCommonGroup(group)) {
               max = Math.max(max, page(group, 0));
            }
         }

         for (ItemGroup groupx : ItemGroups.getGroupsToDisplay()) {
            if (!isCommonGroup(groupx)) {
               nonCommon++;
            }
         }

         int countedPages = Math.max(0, (nonCommon + 9) / 10 - 1);
         return Math.max(max, countedPages);
      }
   }

   public static boolean isSpecial(ItemGroup group, int page) {
      return isForge() ? isCommonGroup(group) : group != null && group.isSpecial();
   }

   public static boolean isTop(ItemGroup group, int page) {
      if (isForge()) {
         if (isCommonGroup(group)) {
            return group.getType() == Type.SEARCH;
         }

         if (page == 0) {
            List<ItemGroup> vanillaGroups = groups().stream().filter(CreativeInventoryTabs::isVanillaGroup).filter(g -> !isCommonGroup(g)).toList();
            int idx = vanillaGroups.indexOf(group);
            if (idx >= 0) {
               return idx < 5;
            }
         } else {
            List<ItemGroup> moddedGroups = groups().stream().filter(g -> !isVanillaGroup(g) && !isCommonGroup(g)).toList();
            int pageStart = (page - 1) * 10;
            int idx = moddedGroups.indexOf(group) - pageStart;
            if (idx >= 0 && idx < 10) {
               return idx < 5;
            }
         }
      }

      return group != null && group.getRow() == Row.TOP;
   }

   public static int getColumn(ItemGroup group, int page) {
      if (isForge()) {
         if (isCommonGroup(group)) {
            return 6;
         }

         if (page == 0) {
            List<ItemGroup> vanillaGroups = groups().stream().filter(CreativeInventoryTabs::isVanillaGroup).filter(g -> !isCommonGroup(g)).toList();
            int idx = vanillaGroups.indexOf(group);
            if (idx >= 0) {
               return idx % 5;
            }
         } else {
            List<ItemGroup> moddedGroups = groups().stream().filter(g -> !isVanillaGroup(g) && !isCommonGroup(g)).toList();
            int pageStart = (page - 1) * 10;
            int idx = moddedGroups.indexOf(group) - pageStart;
            if (idx >= 0 && idx < 10) {
               return idx % 5;
            }
         }
      }

      return group == null ? 0 : MathHelper.clamp(group.getColumn(), 0, 6);
   }
}
