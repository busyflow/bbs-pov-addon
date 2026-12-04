package Glaxium.POV.mob.mobs;

import Glaxium.POV.mob.MobHandDefinition;

public class SpiderHand extends MobHandDefinition {
   public SpiderHand(String mobId) {
      super(mobId, "right_front_leg", "left_front_leg", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      this.setBonePose("right_front_leg", 4.86F, -7.91F, 5.649F, 9.619F, 12.949F, -26.52F, 1.0F, 1.0F, 1.0F);
      this.setBonePose("left_front_leg", -4.86F, -7.91F, 5.649F, 9.619F, -12.949F, 26.52F, 1.0F, 1.0F, 1.0F);
   }
}
