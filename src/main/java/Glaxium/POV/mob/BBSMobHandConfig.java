package Glaxium.POV.mob;

import Glaxium.POV.mob.mobs.AllayHand;
import Glaxium.POV.mob.mobs.ArmlessHand;
import Glaxium.POV.mob.mobs.BipedHand;
import Glaxium.POV.mob.mobs.BlazeHand;
import Glaxium.POV.mob.mobs.CamelHand;
import Glaxium.POV.mob.mobs.CatHand;
import Glaxium.POV.mob.mobs.CowHand;
import Glaxium.POV.mob.mobs.CreeperHand;
import Glaxium.POV.mob.mobs.FoxHand;
import Glaxium.POV.mob.mobs.FrogHand;
import Glaxium.POV.mob.mobs.HoglinHand;
import Glaxium.POV.mob.mobs.HorseHand;
import Glaxium.POV.mob.mobs.IronGolemHand;
import Glaxium.POV.mob.mobs.LlamaHand;
import Glaxium.POV.mob.mobs.PandaHand;
import Glaxium.POV.mob.mobs.PigHand;
import Glaxium.POV.mob.mobs.PillagerHand;
import Glaxium.POV.mob.mobs.PolarBearHand;
import Glaxium.POV.mob.mobs.RavagerHand;
import Glaxium.POV.mob.mobs.SheepHand;
import Glaxium.POV.mob.mobs.SnowGolemHand;
import Glaxium.POV.mob.mobs.SpiderHand;
import Glaxium.POV.mob.mobs.SquidHand;
import Glaxium.POV.mob.mobs.StriderHand;
import Glaxium.POV.mob.mobs.VexHand;
import Glaxium.POV.mob.mobs.WardenHand;
import Glaxium.POV.mob.mobs.WolfHand;
import Glaxium.POV.mob.mobs.ZombieVillagerHand;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import mchorse.bbs_mod.cubic.model.ArmorSlot;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import net.minecraft.util.Hand;

public class BBSMobHandConfig {
   private static final Map<String, MobHandProvider> PROVIDERS = new HashMap<>();

   public static void register(MobHandProvider provider) {
      if (provider != null && provider.getMobId() != null) {
         PROVIDERS.put(provider.getMobId(), provider);
      }
   }

   public static MobHandProvider get(String mobId) {
      if (mobId == null) {
         return null;
      } else {
         MobHandProvider provider = PROVIDERS.get(mobId);
         if (provider != null) {
            return provider;
         } else {
            if (!mobId.contains(":")) {
               provider = PROVIDERS.get("minecraft:" + mobId);
               if (provider != null) {
                  return provider;
               }
            }

            return new ArmlessHand(mobId);
         }
      }
   }

   public static MobHandProvider get(Form form) {
      return form instanceof MobForm mobForm ? get((String)mobForm.mobID.get()) : null;
   }

   public static ArmorSlot getSlot(MobForm form, Hand hand) {
      MobHandProvider provider = get(form);
      return provider == null ? null : provider.getSlot(hand);
   }

   public static Set<String> getHandBones(Form form) {
      MobHandProvider provider = get(form);
      return provider != null ? provider.getHandBones() : Collections.emptySet();
   }

   public static boolean isHandBone(Form form, String bone) {
      return getHandBones(form).contains(bone);
   }

   public static boolean hasProvider(Form form) {
      return get(form) != null;
   }

   static {
      register(new SheepHand());
      register(new CowHand("minecraft:cow"));
      register(new CowHand("minecraft:mooshroom"));
      register(new PigHand());
      register(new PolarBearHand());
      register(new PandaHand());
      register(new LlamaHand("minecraft:llama"));
      register(new LlamaHand("minecraft:trader_llama"));
      register(new CatHand("minecraft:cat"));
      register(new CatHand("minecraft:ocelot"));
      register(new WolfHand());
      register(new FoxHand());
      register(new HorseHand("minecraft:horse"));
      register(new HorseHand("minecraft:donkey"));
      register(new HorseHand("minecraft:mule"));
      register(new HorseHand("minecraft:skeleton_horse"));
      register(new HorseHand("minecraft:zombie_horse"));
      register(new CamelHand());
      register(new FrogHand());
      register(new SpiderHand("minecraft:spider"));
      register(new SpiderHand("minecraft:cave_spider"));
      register(new CreeperHand());
      register(new BlazeHand());
      register(new IronGolemHand());
      register(new SnowGolemHand());
      register(new RavagerHand());
      register(new HoglinHand("minecraft:hoglin"));
      register(new HoglinHand("minecraft:zoglin"));
      register(new StriderHand());
      register(new WardenHand());
      register(new AllayHand());
      register(new VexHand());
      register(new PillagerHand("minecraft:pillager"));
      register(new PillagerHand("minecraft:evoker"));
      register(new PillagerHand("minecraft:vindicator"));
      register(new PillagerHand("minecraft:illusioner"));
      register(new BipedHand("minecraft:zombie"));
      register(new BipedHand("minecraft:skeleton"));
      register(new BipedHand("minecraft:husk"));
      register(new BipedHand("minecraft:stray"));
      register(new BipedHand("minecraft:drowned"));
      register(new BipedHand("minecraft:wither_skeleton"));
      register(new BipedHand("minecraft:zombified_piglin"));
      register(new BipedHand("minecraft:piglin"));
      register(new BipedHand("minecraft:piglin_brute"));
      register(new BipedHand("minecraft:enderman"));
      register(new BipedHand("minecraft:giant"));
      register(new ZombieVillagerHand());
      register(new SquidHand("minecraft:squid"));
      register(new SquidHand("minecraft:glow_squid"));
      register(new ArmlessHand("minecraft:villager"));
      register(new ArmlessHand("minecraft:wandering_trader"));
      register(new ArmlessHand("minecraft:witch"));
      register(new ArmlessHand("minecraft:chicken"));
      register(new ArmlessHand("minecraft:parrot"));
      register(new ArmlessHand("minecraft:sniffer"));
      register(new ArmlessHand("minecraft:turtle"));
      register(new ArmlessHand("minecraft:goat"));
      register(new ArmlessHand("minecraft:rabbit"));
      register(new ArmlessHand("minecraft:dolphin"));
      register(new ArmlessHand("minecraft:guardian"));
      register(new ArmlessHand("minecraft:elder_guardian"));
      register(new ArmlessHand("minecraft:bat"));
      register(new ArmlessHand("minecraft:slime"));
      register(new ArmlessHand("minecraft:magma_cube"));
      register(new ArmlessHand("minecraft:ghast"));
      register(new ArmlessHand("minecraft:shulker"));
      register(new ArmlessHand("minecraft:bee"));
      register(new ArmlessHand("minecraft:silverfish"));
      register(new ArmlessHand("minecraft:endermite"));
      register(new ArmlessHand("minecraft:phantom"));
      register(new ArmlessHand("minecraft:pufferfish"));
      register(new ArmlessHand("minecraft:cod"));
      register(new ArmlessHand("minecraft:salmon"));
      register(new ArmlessHand("minecraft:tropical_fish"));
      register(new ArmlessHand("minecraft:tadpole"));
      register(new ArmlessHand("minecraft:axolotl"));
      register(new ArmlessHand("minecraft:ender_dragon"));
      register(new ArmlessHand("minecraft:wither"));
   }
}
