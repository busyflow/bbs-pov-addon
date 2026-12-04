package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.mob.MobDimensionsHelper;
import mchorse.bbs_mod.forms.forms.MobForm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {MobForm.class},
   remap = false
)
public abstract class MobFormPovMixin {
   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void bbsPov$initMobDimensions(CallbackInfo ci) {
      MobForm self = (MobForm)(Object)this;
      MobDimensionsHelper.applyDefaultsToMobForm(self);
      self.mobID.postCallback((value, flag) -> MobDimensionsHelper.applyDefaultsToMobForm(self));
      self.mobNBT.postCallback((value, flag) -> MobDimensionsHelper.applyDefaultsToMobForm(self));
   }
}
