package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.mob.MobDimensionsHelper;
import mchorse.bbs_mod.entity.ActorEntity;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.MobForm;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ActorEntity.class})
public abstract class ActorEntityPovMixin {
   @Shadow(
      remap = false
   )
   public Form form;

   @Inject(
      method = {"getDimensions"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void bbsPov$getActorMobDimensions(EntityPose pose, CallbackInfoReturnable<EntityDimensions> cir) {
      if (this.form instanceof MobForm mobForm && !(Boolean)this.form.hitbox.get()) {
         EntityDimensions dims = MobDimensionsHelper.getDimensions(mobForm);
         if (dims != null) {
            float height = dims.height * (pose == EntityPose.CROUCHING ? 0.9F : 1.0F);
            cir.setReturnValue(dims.fixed ? EntityDimensions.fixed(dims.width, height) : EntityDimensions.changing(dims.width, height));
         }
      }
   }

   @Inject(
      method = {"getActiveEyeHeight"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void bbsPov$getActorMobEyeHeight(EntityPose pose, EntityDimensions dimensions, CallbackInfoReturnable<Float> cir) {
      if (this.form instanceof MobForm mobForm && !(Boolean)this.form.hitbox.get()) {
         double eye = MobDimensionsHelper.getEyeHeight(mobForm, 1.62);
         cir.setReturnValue((float)(pose == EntityPose.CROUCHING ? eye * 0.85 : eye));
      }
   }
}
