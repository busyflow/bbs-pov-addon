package Glaxium.POV.hud.editor;

import Glaxium.POV.hud.RecordedHudData;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.IUIElement;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIKeyframeFactory;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;

public class UIExperienceKeyframeFactory extends UIKeyframeFactory<Double> {
   private final RecordedHudData hud;
   private final UITrackpad progress;
   private final UITrackpad level;

   public UIExperienceKeyframeFactory(UITrackValue<Double> track, UIKeyframes editor, RecordedHudData hud) {
      super(track, editor);
      this.hud = hud;
      this.progress = new UITrackpad(val -> {
         double clamped = Math.max(0.0, Math.min(1.0, val));
         this.setValue(clamped);
      });
      this.progress.limit(0.0, 1.0, false);
      this.progress.setValue(track.getValue());
      this.level = new UITrackpad(val -> {
         int lvl = Math.max(0, Math.min(9999, (int)Math.round(val)));
         if (this.hud != null) {
            setChannelValue(this.hud.experienceLevel, this.track.getValueTick(), lvl);
            if (this.editor != null) {
               this.editor.triggerChange();
            }
         }
      });
      this.level.limit(0.0, 9999.0, true);
      this.level.setValue(this.hud != null ? (double)getChannelValue(this.hud.experienceLevel, track.getValueTick(), 0).intValue() : 0.0);
      this.scroll.add(new IUIElement[]{UI.labelRow(IKey.constant("Progress"), this.progress), UI.labelRow(IKey.constant("Level"), this.level)});
   }

   public void update() {
      super.update();
      this.progress.setValue(this.getDisplayValue());
      if (this.hud != null) {
         this.level.setValue((double)getChannelValue(this.hud.experienceLevel, this.track.getValueTick(), 0).intValue());
      }
   }

   public void render(UIContext context) {
      context.batcher.box((float)this.area.x, (float)this.area.y, (float)this.area.ex(), (float)this.area.ey(), -15461356);
      super.render(context);
   }

   static <T> void setChannelValue(KeyframeChannel<T> channel, float tick, T value) {
      if (channel != null) {
         for (Keyframe<T> kf : channel.getKeyframes()) {
            if (Math.abs(kf.getTick() - tick) < 0.001F) {
               kf.setValue(value, true);
               return;
            }
         }

         channel.insert(tick, value);
      }
   }

   static <T> void setChannelValue(Keyframe<?> keyframe, KeyframeChannel<T> channel, float tick, T value) {
      if (channel != null) {
         if (keyframe != null && keyframe.getParent() == channel) {
            ((Keyframe<T>)keyframe).setValue(value, true);
         } else {
            setChannelValue(channel, tick, value);
         }
      }
   }

   static <T> T getChannelValue(KeyframeChannel<T> channel, float tick, T fallback) {
      return (T)(channel == null ? fallback : channel.interpolate(tick, fallback));
   }

   static <T> T getChannelValue(Keyframe<?> keyframe, KeyframeChannel<T> channel, float tick, T fallback) {
      if (channel == null) {
         return fallback;
      } else {
         return (T)(keyframe != null && keyframe.getParent() == channel ? keyframe.getValue() : getChannelValue(channel, tick, fallback));
      }
   }
}
