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

public class UIAbsorptionKeyframeFactory extends UIKeyframeFactory<Integer> {
   private final RecordedHudData hud;
   private final UITrackpad absorption;
   private final UITrackpad container;
   private final UIToggle flash;

   public UIAbsorptionKeyframeFactory(UITrackValue<Integer> track, UIKeyframes editor, RecordedHudData hud) {
      super(track, editor);
      this.hud = hud;
      this.absorption = new UITrackpad(val -> {
         int a = Math.max(0, (int)Math.round(val));
         this.setValue(a);
      });
      this.absorption.limit(0.0, Float.MAX_VALUE, true);
      this.absorption.setValue((double)track.getValue().intValue());
      this.container = new UITrackpad(val -> {
         int c = Math.max(0, (int)Math.round(val));
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.absorptionContainer, this.track.getValueTick(), c);
            if (this.editor != null) {
               this.editor.triggerChange();
            }
         }
      });
      this.container.limit(0.0, Float.MAX_VALUE, true);
      this.container
         .setValue(this.hud != null ? (double)UIExperienceKeyframeFactory.getChannelValue(this.hud.absorptionContainer, track.getValueTick(), 0).intValue() : 0.0);
      boolean currentFlash = this.hud != null && UIExperienceKeyframeFactory.getChannelValue(this.hud.absorptionFlash, track.getValueTick(), false);
      this.flash = new UIToggle(IKey.constant("Golden Heart Flash"), currentFlash, toggle -> {
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.absorptionFlash, this.track.getValueTick(), toggle.getValue());
            if (this.editor != null) {
               this.editor.triggerChange();
            }
         }
      });
      this.scroll
         .add(new IUIElement[]{this.flash, UI.labelRow(IKey.constant("Absorption"), this.absorption), UI.labelRow(IKey.constant("Container"), this.container)});
   }

   public void update() {
      super.update();
      this.absorption.setValue((double)this.getDisplayValue().intValue());
      if (this.hud != null) {
         this.container.setValue((double)UIExperienceKeyframeFactory.getChannelValue(this.hud.absorptionContainer, this.track.getValueTick(), 0).intValue());
         this.flash.setValue(UIExperienceKeyframeFactory.getChannelValue(this.hud.absorptionFlash, this.track.getValueTick(), false));
      }
   }

   public void render(UIContext context) {
      context.batcher.box((float)this.area.x, (float)this.area.y, (float)this.area.ex(), (float)this.area.ey(), -15461356);
      super.render(context);
   }
}
