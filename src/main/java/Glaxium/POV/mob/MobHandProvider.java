package Glaxium.POV.mob;

import java.util.Set;
import mchorse.bbs_mod.cubic.model.ArmorSlot;
import mchorse.bbs_mod.utils.pose.Pose;
import net.minecraft.util.Hand;

public interface MobHandProvider {
   String getMobId();

   ArmorSlot getSlot(Hand var1);

   Set<String> getHandBones();

   default Pose getDefaultPose() {
      return null;
   }
}
