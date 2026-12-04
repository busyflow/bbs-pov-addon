package Glaxium.POV.hud.editor;

import Glaxium.POV.hud.RecordedHudData;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.IUIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIKeyframeFactory;
import mchorse.bbs_mod.ui.utils.UI;

public class UIHungerKeyframeFactory extends UIKeyframeFactory<Integer> {
   private final RecordedHudData hud;
   private final UITrackpad hunger;
   private final UITrackpad container;
   private final UIToggle hungerEffect;

   public UIHungerKeyframeFactory(UITrackValue<Integer> track, UIKeyframes editor, RecordedHudData hud) {
      super(track, editor);
      this.hud = hud;
      this.hunger = new UITrackpad(val -> {
         int h = Math.max(0, (int)Math.round(val));
         this.setValue(h);
      });
      this.hunger.limit(0.0, Float.MAX_VALUE, true);
      this.hunger.setValue((double)track.getValue().intValue());
      this.container = new UITrackpad(val -> {
         int c = Math.max(0, (int)Math.round(val));
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.hungerContainer, this.track.getValueTick(), c);
            if (this.editor != null) {
               this.editor.triggerChange();
            }
         }
      });
      this.container.limit(0.0, Float.MAX_VALUE, true);
      this.container
         .setValue(this.hud != null ? (double)UIExperienceKeyframeFactory.getChannelValue(this.hud.hungerContainer, track.getValueTick(), 20).intValue() : 20.0);
      boolean currentEffect = this.hud != null && UIExperienceKeyframeFactory.getChannelValue(this.hud.hungerEffect, track.getValueTick(), false);
      this.hungerEffect = new UIToggle(IKey.constant("Hunger Effect"), currentEffect, toggle -> {
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.hungerEffect, this.track.getValueTick(), toggle.getValue());
            if (this.editor != null) {
               this.editor.triggerChange();
            }
         }
      });
      this.scroll
         .add(
            new IUIElement[]{this.hungerEffect, UI.labelRow(IKey.constant("Food Level"), this.hunger), UI.labelRow(IKey.constant("Container"), this.container)}
         );
   }

   public void update() {
      super.update();
      this.hunger.setValue((double)this.getDisplayValue().intValue());
      if (this.hud != null) {
         this.container.setValue((double)UIExperienceKeyframeFactory.getChannelValue(this.hud.hungerContainer, this.track.getValueTick(), 20).intValue());
         this.hungerEffect.setValue(UIExperienceKeyframeFactory.getChannelValue(this.hud.hungerEffect, this.track.getValueTick(), false));
      }
   }

   public void render(UIContext context) {
      context.batcher.box((float)this.area.x, (float)this.area.y, (float)this.area.ex(), (float)this.area.ey(), -15461356);
      super.render(context);
   }
}
