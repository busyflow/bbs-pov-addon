package Glaxium.POV.hud.editor;

import Glaxium.POV.hud.RecordedHudData;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.IUIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIKeyframeFactory;
import mchorse.bbs_mod.ui.utils.UI;

public class UIHealthKeyframeFactory extends UIKeyframeFactory<Integer> {
   private final RecordedHudData hud;
   private final UITrackpad health;
   private final UITrackpad previousHealth;
   private final UITrackpad container;
   private final UICirculate heartType;
   private final UIToggle hardcore;
   private final UIToggle regeneration;
   private final UIToggle flash;

   public UIHealthKeyframeFactory(UITrackValue<Integer> track, UIKeyframes editor, RecordedHudData hud) {
      super(track, editor);
      this.hud = hud;
      this.health = new UITrackpad(val -> {
         int h = Math.max(0, (int)Math.round(val));
         this.setValue(h);
      });
      this.health.limit(0.0, Float.MAX_VALUE, true);
      this.health.setValue((double)track.getValue().intValue());
      this.previousHealth = new UITrackpad(val -> {
         int ph = Math.max(0, (int)Math.round(val));
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.previousHealth, this.track.getValueTick(), ph);
            if (this.editor != null) {
               this.editor.triggerChange();
            }
         }
      });
      this.previousHealth.limit(0.0, Float.MAX_VALUE, true);
      this.previousHealth
         .setValue(this.hud != null ? (double)UIExperienceKeyframeFactory.getChannelValue(this.hud.previousHealth, track.getValueTick(), 20).intValue() : 20.0);
      this.container = new UITrackpad(val -> {
         int c = Math.max(0, (int)Math.round(val));
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.healthContainer, this.track.getValueTick(), c);
            if (this.editor != null) {
               this.editor.triggerChange();
            }
         }
      });
      this.container.limit(0.0, Float.MAX_VALUE, true);
      this.container
         .setValue(this.hud != null ? (double)UIExperienceKeyframeFactory.getChannelValue(this.hud.healthContainer, track.getValueTick(), 20).intValue() : 20.0);
      this.heartType = new UICirculate(circulate -> {
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.heartType, this.track.getValueTick(), circulate.getValue());
         }
      });
      this.heartType.addLabel(IKey.constant("Normal"));
      this.heartType.addLabel(IKey.constant("Poisoned"));
      this.heartType.addLabel(IKey.constant("Withered"));
      this.heartType.addLabel(IKey.constant("Absorbing"));
      this.heartType.addLabel(IKey.constant("Frozen"));
      this.heartType.setValue(this.hud != null ? UIExperienceKeyframeFactory.getChannelValue(this.hud.heartType, track.getValueTick(), 0) : 0);
      boolean currentHardcore = this.hud != null && UIExperienceKeyframeFactory.getChannelValue(this.hud.hardcore, track.getValueTick(), false);
      this.hardcore = new UIToggle(IKey.constant("Hardcore"), currentHardcore, toggle -> {
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.hardcore, this.track.getValueTick(), toggle.getValue());
         }
      });
      boolean currentRegen = this.hud != null && UIExperienceKeyframeFactory.getChannelValue(this.hud.regeneration, track.getValueTick(), false);
      this.regeneration = new UIToggle(IKey.constant("Heart Regeneration"), currentRegen, toggle -> {
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.regeneration, this.track.getValueTick(), toggle.getValue());
         }
      });
      boolean currentFlash = this.hud != null && UIExperienceKeyframeFactory.getChannelValue(this.hud.heartFlash, track.getValueTick(), false);
      this.flash = new UIToggle(IKey.constant("Health Flash"), currentFlash, toggle -> {
         if (this.hud != null) {
            UIExperienceKeyframeFactory.setChannelValue(this.hud.heartFlash, this.track.getValueTick(), toggle.getValue());
         }
      });
      this.scroll
         .add(
            new IUIElement[]{
               this.hardcore,
               this.regeneration,
               this.flash,
               UI.labelRow(IKey.constant("Heart Type"), this.heartType),
               UI.labelRow(IKey.constant("Health"), this.health),
               UI.labelRow(IKey.constant("Previous Health"), this.previousHealth),
               UI.labelRow(IKey.constant("Container"), this.container)
            }
         );
   }

   public void update() {
      super.update();
      this.health.setValue((double)this.getDisplayValue().intValue());
      if (this.hud != null) {
         this.previousHealth.setValue((double)UIExperienceKeyframeFactory.getChannelValue(this.hud.previousHealth, this.track.getValueTick(), 20).intValue());
         this.container.setValue((double)UIExperienceKeyframeFactory.getChannelValue(this.hud.healthContainer, this.track.getValueTick(), 20).intValue());
         this.heartType.setValue(UIExperienceKeyframeFactory.getChannelValue(this.hud.heartType, this.track.getValueTick(), 0));
         this.hardcore.setValue(UIExperienceKeyframeFactory.getChannelValue(this.hud.hardcore, this.track.getValueTick(), false));
         this.regeneration.setValue(UIExperienceKeyframeFactory.getChannelValue(this.hud.regeneration, this.track.getValueTick(), false));
         this.flash.setValue(UIExperienceKeyframeFactory.getChannelValue(this.hud.heartFlash, this.track.getValueTick(), false));
      }
   }

   public void render(UIContext context) {
      context.batcher.box((float)this.area.x, (float)this.area.y, (float)this.area.ex(), (float)this.area.ey(), -15461356);
      super.render(context);
   }
}
