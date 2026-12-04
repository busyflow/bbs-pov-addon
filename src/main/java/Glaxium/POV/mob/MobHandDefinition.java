package Glaxium.POV.mob;

import java.util.Set;
import mchorse.bbs_mod.cubic.model.ArmorSlot;
import mchorse.bbs_mod.utils.pose.Pose;
import mchorse.bbs_mod.utils.pose.PoseTransform;
import net.minecraft.util.Hand;

public class MobHandDefinition implements MobHandProvider {
   private final String mobId;
   private final ArmorSlot fpMain = new ArmorSlot();
   private final ArmorSlot fpOffhand = new ArmorSlot();
   protected final Pose defaultPose = new Pose();

   public MobHandDefinition(String mobId, String mainBone, String offhandBone) {
      this(mobId, mainBone, offhandBone, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   public MobHandDefinition(String mobId, String mainBone, String offhandBone, float tx, float ty, float tz, float rx, float ry, float rz) {
      this(mobId, mainBone, offhandBone, tx, ty, tz, rx, ry, rz, 1.0F, 1.0F, 1.0F);
   }

   public MobHandDefinition(
      String mobId, String mainBone, String offhandBone, float tx, float ty, float tz, float rx, float ry, float rz, float sx, float sy, float sz
   ) {
      this.mobId = mobId;
      this.fpMain.group = mainBone;
      this.fpOffhand.group = offhandBone != null ? offhandBone : "";
      this.fpMain.transform.translate.set(tx, ty, tz);
      this.fpMain.transform.rotate.set(rx, ry, rz);
      this.fpMain.transform.scale.set(sx, sy, sz);
      this.fpOffhand.transform.translate.set(-tx, ty, tz);
      this.fpOffhand.transform.rotate.set(rx, -ry, -rz);
      this.fpOffhand.transform.scale.set(sx, sy, sz);
   }

   public void setBonePose(String bone, float tx, float ty, float tz, float rx, float ry, float rz, float sx, float sy, float sz) {
      PoseTransform pt = new PoseTransform();
      pt.translate.set(tx, ty, tz);
      pt.rotate.set(rx, ry, rz);
      pt.scale.set(sx, sy, sz);
      this.defaultPose.transforms.put(bone, pt);
   }

   @Override
   public Pose getDefaultPose() {
      return this.defaultPose;
   }

   @Override
   public String getMobId() {
      return this.mobId;
   }

   @Override
   public ArmorSlot getSlot(Hand hand) {
      return hand == Hand.MAIN_HAND ? this.fpMain : this.fpOffhand;
   }

   @Override
   public Set<String> getHandBones() {
      if (this.fpMain.group != null && !this.fpMain.group.isEmpty() && this.fpOffhand.group != null && !this.fpOffhand.group.isEmpty()) {
         return Set.of(this.fpMain.group, this.fpOffhand.group);
      } else {
         return this.fpMain.group != null && !this.fpMain.group.isEmpty() ? Set.of(this.fpMain.group) : Set.of();
      }
   }

   public ArmorSlot getFpMain() {
      return this.fpMain;
   }

   public ArmorSlot getFpOffhand() {
      return this.fpOffhand;
   }
}
