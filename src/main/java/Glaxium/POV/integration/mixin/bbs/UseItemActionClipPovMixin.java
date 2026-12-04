package Glaxium.POV.integration.mixin.bbs;

import Glaxium.POV.hand.RecordedHandData;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import mchorse.bbs_mod.actions.SuperFakePlayer;
import mchorse.bbs_mod.actions.types.item.UseItemActionClip;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ThrowablePotionItem;
import net.minecraft.util.UseAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {UseItemActionClip.class},
   remap = false
)
public abstract class UseItemActionClipPovMixin {
   @Inject(
      method = {"applyAction"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void bbsPov$filterRejectedUse(LivingEntity actor, SuperFakePlayer fakePlayer, Film film, Replay replay, int tick, CallbackInfo info) {
      if (replay.keyframes instanceof ReplayKeyframesPovAccess access) {
         UseItemActionClip clip = (UseItemActionClip)(Object)this;
         ItemStack stack = (ItemStack)clip.itemStack.get();
         if (stack != null && !stack.isEmpty() && !(stack.getItem() instanceof ThrowablePotionItem) && stack.getUseAction() != UseAction.NONE) {
            RecordedHandData hand = access.bbsPov$getHand();
            if (hand == null || hand.activeHand.isEmpty()) {
               return;
            }
            boolean mainHand = (Boolean)clip.hand.get();
            int expected = mainHand ? 1 : 2;
            int active = (Integer)hand.activeHand.interpolate((float)tick, 0);
            if (active != expected) {
               info.cancel();
            }
         }
      }
   }
}
