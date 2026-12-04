package Glaxium.POV.hud.editor;

import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UIKeyframeFactory;
import mchorse.bbs_mod.utils.keyframes.Keyframe;

public class UIHotbarIntegerKeyframeFactory extends UIKeyframeFactory<Integer> {
   private UITrackpad value = new UITrackpad(this::setValue);

   public UIHotbarIntegerKeyframeFactory(UITrackValue<Integer> track, UIKeyframes editor) {
      super(track, editor);
      this.value.integer();
      this.value.setValue((double)((Integer)track.getValue()).intValue());
      this.scroll.add(this.value);
   }

   public void update() {
      super.update();
      this.value.setValue((double)((Integer)this.track.getValue()).intValue());
   }
}
