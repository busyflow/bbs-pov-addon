package Glaxium.POV.mob;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class MobDimensionsHelper {
   private static final Map<String, Float> EYE_HEIGHTS = new HashMap<>();
   private static final Map<String, MobDimensionsHelper.ResolvedDimensions> NBT_CACHE = new ConcurrentHashMap<>();

   private MobDimensionsHelper() {
   }

   public static EntityDimensions getDimensions(String mobId) {
      return getDimensions(mobId, null);
   }

   public static EntityDimensions getDimensions(MobForm mobForm) {
      return mobForm == null ? null : getDimensions((String)mobForm.mobID.get(), (String)mobForm.mobNBT.get());
   }

   public static EntityDimensions getDimensions(String mobId, String mobNbt) {
      MobDimensionsHelper.ResolvedDimensions resolved = resolve(mobId, mobNbt);
      return resolved != null ? resolved.dimensions() : null;
   }

   private static MobDimensionsHelper.ResolvedDimensions resolve(String mobId, String mobNbt) {
      if (mobId != null && !mobId.isBlank()) {
         Identifier id = Identifier.tryParse(mobId);
         if (id != null && Registries.ENTITY_TYPE.containsId(id)) {
            EntityType<?> type = (EntityType<?>)Registries.ENTITY_TYPE.get(id);
            if (type == null) {
               return null;
            } else {
               if (mobNbt != null && !mobNbt.isBlank()) {
                  String cacheKey = mobId + "\u0000" + mobNbt;
                  MobDimensionsHelper.ResolvedDimensions cached = NBT_CACHE.get(cacheKey);
                  if (cached != null) {
                     return cached;
                  }

                  MinecraftClient client = MinecraftClient.getInstance();
                  if (client != null && client.world != null) {
                     try {
                        Entity entity = type.create(client.world);
                        if (entity != null) {
                           NbtCompound nbt = StringNbtReader.parse(mobNbt);
                           entity.readNbt(nbt);
                           entity.calculateDimensions();
                           EntityDimensions dims = entity.getDimensions(EntityPose.STANDING);
                           float eye = entity.getEyeHeight(EntityPose.STANDING);
                           if (dims != null) {
                              if (NBT_CACHE.size() >= 256) {
                                 NBT_CACHE.clear();
                              }

                              MobDimensionsHelper.ResolvedDimensions result = new MobDimensionsHelper.ResolvedDimensions(dims, eye);
                              NBT_CACHE.put(cacheKey, result);
                              return result;
                           }
                        }
                     } catch (Throwable ignored) {
                     }
                  }
               }

               EntityDimensions base = type.getDimensions();
               if (base == null) {
                  return null;
               } else {
                  double eye = getDefaultEyeHeight(mobId, (double)base.height * 0.85);
                  return new MobDimensionsHelper.ResolvedDimensions(base, (float)eye);
               }
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static double getDefaultEyeHeight(String mobId, double fallback) {
      if (mobId != null) {
         String key = mobId.contains(":") ? mobId : "minecraft:" + mobId;
         Float eye = EYE_HEIGHTS.get(key);
         if (eye != null) {
            return (double)eye.floatValue();
         }

         EntityType<?> type = null;
         Identifier id = Identifier.tryParse(mobId);
         if (id != null && Registries.ENTITY_TYPE.containsId(id)) {
            type = (EntityType<?>)Registries.ENTITY_TYPE.get(id);
         }

         EntityDimensions dims = type != null ? type.getDimensions() : null;
         if (dims != null) {
            return (double)(dims.height * 0.85F);
         }
      }

      return fallback;
   }

   public static double getEyeHeight(String mobId, double fallback) {
      return getDefaultEyeHeight(mobId, fallback);
   }

   public static double getEyeHeight(Form form, double fallback) {
      if (form instanceof MobForm mobForm) {
         MobDimensionsHelper.ResolvedDimensions resolved = resolve((String)mobForm.mobID.get(), (String)mobForm.mobNBT.get());
         return resolved != null ? (double)resolved.eyeHeight() : getDefaultEyeHeight((String)mobForm.mobID.get(), fallback);
      } else {
         return fallback;
      }
   }

   public static void applyDefaultsToMobForm(MobForm mobForm) {
      if (mobForm != null) {
         MobDimensionsHelper.ResolvedDimensions resolved = resolve((String)mobForm.mobID.get(), (String)mobForm.mobNBT.get());
         if (resolved != null && resolved.dimensions() != null) {
            EntityDimensions dims = resolved.dimensions();
            mobForm.hitboxWidth.set(dims.width);
            mobForm.hitboxHeight.set(dims.height);
            float ratio = dims.height > 0.0F ? resolved.eyeHeight() / dims.height : 0.9F;
            mobForm.hitboxEyeHeight.set(ratio);
         }
      }
   }

   static {
      EYE_HEIGHTS.put("minecraft:allay", 0.36F);
      EYE_HEIGHTS.put("minecraft:axolotl", 0.273F);
      EYE_HEIGHTS.put("minecraft:bat", 0.45F);
      EYE_HEIGHTS.put("minecraft:bee", 0.3F);
      EYE_HEIGHTS.put("minecraft:blaze", 1.53F);
      EYE_HEIGHTS.put("minecraft:camel", 2.275F);
      EYE_HEIGHTS.put("minecraft:cat", 0.595F);
      EYE_HEIGHTS.put("minecraft:cave_spider", 0.45F);
      EYE_HEIGHTS.put("minecraft:chicken", 0.644F);
      EYE_HEIGHTS.put("minecraft:cod", 0.195F);
      EYE_HEIGHTS.put("minecraft:cow", 1.2F);
      EYE_HEIGHTS.put("minecraft:creeper", 1.445F);
      EYE_HEIGHTS.put("minecraft:dolphin", 0.3F);
      EYE_HEIGHTS.put("minecraft:donkey", 1.425F);
      EYE_HEIGHTS.put("minecraft:drowned", 1.74F);
      EYE_HEIGHTS.put("minecraft:elder_guardian", 0.99875F);
      EYE_HEIGHTS.put("minecraft:ender_dragon", 4.0F);
      EYE_HEIGHTS.put("minecraft:enderman", 2.55F);
      EYE_HEIGHTS.put("minecraft:endermite", 0.13F);
      EYE_HEIGHTS.put("minecraft:evoker", 1.62F);
      EYE_HEIGHTS.put("minecraft:fox", 0.4F);
      EYE_HEIGHTS.put("minecraft:frog", 0.375F);
      EYE_HEIGHTS.put("minecraft:ghast", 2.0F);
      EYE_HEIGHTS.put("minecraft:giant", 10.44F);
      EYE_HEIGHTS.put("minecraft:glow_squid", 0.4F);
      EYE_HEIGHTS.put("minecraft:goat", 1.105F);
      EYE_HEIGHTS.put("minecraft:guardian", 0.425F);
      EYE_HEIGHTS.put("minecraft:hoglin", 1.19F);
      EYE_HEIGHTS.put("minecraft:horse", 1.52F);
      EYE_HEIGHTS.put("minecraft:husk", 1.74F);
      EYE_HEIGHTS.put("minecraft:illusioner", 1.62F);
      EYE_HEIGHTS.put("minecraft:iron_golem", 2.36F);
      EYE_HEIGHTS.put("minecraft:llama", 1.7765F);
      EYE_HEIGHTS.put("minecraft:magma_cube", 0.318F);
      EYE_HEIGHTS.put("minecraft:mule", 1.52F);
      EYE_HEIGHTS.put("minecraft:ocelot", 0.595F);
      EYE_HEIGHTS.put("minecraft:panda", 1.0625F);
      EYE_HEIGHTS.put("minecraft:parrot", 0.54F);
      EYE_HEIGHTS.put("minecraft:phantom", 0.25F);
      EYE_HEIGHTS.put("minecraft:pig", 0.765F);
      EYE_HEIGHTS.put("minecraft:piglin", 1.74F);
      EYE_HEIGHTS.put("minecraft:piglin_brute", 1.74F);
      EYE_HEIGHTS.put("minecraft:pillager", 1.62F);
      EYE_HEIGHTS.put("minecraft:polar_bear", 1.19F);
      EYE_HEIGHTS.put("minecraft:pufferfish", 0.455F);
      EYE_HEIGHTS.put("minecraft:rabbit", 0.35F);
      EYE_HEIGHTS.put("minecraft:ravager", 1.87F);
      EYE_HEIGHTS.put("minecraft:salmon", 0.26F);
      EYE_HEIGHTS.put("minecraft:sheep", 1.105F);
      EYE_HEIGHTS.put("minecraft:shulker", 0.5F);
      EYE_HEIGHTS.put("minecraft:silverfish", 0.13F);
      EYE_HEIGHTS.put("minecraft:skeleton", 1.74F);
      EYE_HEIGHTS.put("minecraft:skeleton_horse", 1.52F);
      EYE_HEIGHTS.put("minecraft:slime", 0.318F);
      EYE_HEIGHTS.put("minecraft:sniffer", 1.3125F);
      EYE_HEIGHTS.put("minecraft:snow_golem", 1.7F);
      EYE_HEIGHTS.put("minecraft:spider", 0.65F);
      EYE_HEIGHTS.put("minecraft:squid", 0.4F);
      EYE_HEIGHTS.put("minecraft:stray", 1.74F);
      EYE_HEIGHTS.put("minecraft:strider", 1.5F);
      EYE_HEIGHTS.put("minecraft:tadpole", 0.195F);
      EYE_HEIGHTS.put("minecraft:trader_llama", 1.7765F);
      EYE_HEIGHTS.put("minecraft:tropical_fish", 0.26F);
      EYE_HEIGHTS.put("minecraft:turtle", 0.16F);
      EYE_HEIGHTS.put("minecraft:vex", 0.64F);
      EYE_HEIGHTS.put("minecraft:villager", 1.62F);
      EYE_HEIGHTS.put("minecraft:vindicator", 1.62F);
      EYE_HEIGHTS.put("minecraft:wandering_trader", 1.62F);
      EYE_HEIGHTS.put("minecraft:warden", 2.61F);
      EYE_HEIGHTS.put("minecraft:witch", 1.62F);
      EYE_HEIGHTS.put("minecraft:wither", 2.975F);
      EYE_HEIGHTS.put("minecraft:wither_skeleton", 2.1F);
      EYE_HEIGHTS.put("minecraft:wolf", 0.7225F);
      EYE_HEIGHTS.put("minecraft:zoglin", 1.19F);
      EYE_HEIGHTS.put("minecraft:zombie", 1.74F);
      EYE_HEIGHTS.put("minecraft:zombie_horse", 1.52F);
      EYE_HEIGHTS.put("minecraft:zombie_villager", 1.62F);
      EYE_HEIGHTS.put("minecraft:zombified_piglin", 1.74F);
   }

   private static record ResolvedDimensions(EntityDimensions dimensions, float eyeHeight) {
   }
}
