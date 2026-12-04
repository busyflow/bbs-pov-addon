package Glaxium.POV.hud.editor;

import Glaxium.POV.hud.RecordedHudData;
import java.util.List;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.IUIElement;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories.UITransformKeyframeFactory;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import mchorse.bbs_mod.utils.pose.Transform;

public final class UIHotbarTransformKeyframeFactory extends UITransformKeyframeFactory {
   private final KeyframeChannel<Boolean> visibilityChannel;
   private UIToggle visibleToggle;

   public UIHotbarTransformKeyframeFactory(UITrackValue<Transform> track, UIKeyframes editor) {
      this(track, editor, null, null);
   }

   public UIHotbarTransformKeyframeFactory(UITrackValue<Transform> track, UIKeyframes editor, RecordedHudData hud, String sheetId) {
      super(track, editor);
      this.visibilityChannel = resolveVisibilityChannel(track.getKeyframe(), sheetId, hud);
      if (this.visibilityChannel != null) {
         boolean currentVisible = UIExperienceKeyframeFactory.getChannelValue(this.visibilityChannel, track.getValueTick(), true);
         this.visibleToggle = new UIToggle(IKey.constant("Visible"), currentVisible, toggle -> {
            UIExperienceKeyframeFactory.setChannelValue(this.visibilityChannel, this.track.getValueTick(), toggle.getValue());
            if (this.editor != null) {
               this.editor.triggerChange();
            }
         });
         this.scroll.addBefore(this.transform, this.visibleToggle);
      }

      List<IUIElement> rows = List.copyOf(this.transform.getChildren());
      this.transform.tz.removeFromParent();
      this.transform.sz.removeFromParent();
      this.transform.rx.removeFromParent();
      this.transform.ry.removeFromParent();
      if (rows.size() > 3 && rows.get(3) instanceof UIElement rotateRowElement && !rotateRowElement.getChildren().isEmpty()) {
         ((UIElement)rotateRowElement.getChildren().get(0)).setEnabled(false);
      }

      if (!rows.isEmpty()) {
         this.transform.remove((UIElement)rows.get(0));
      }

      for (int i = 4; i < rows.size(); i++) {
         this.transform.remove((UIElement)rows.get(i));
      }

      this.transform.h(48);
      if (this.transform instanceof IUIPropTransform2DLayout layout) {
         layout.bbsPov$set2DLayout(true);
      }
   }

   private static KeyframeChannel<Boolean> resolveVisibilityChannel(Keyframe<Transform> keyframe, String sheetId, RecordedHudData hud) {
      if (hud == null) {
         return null;
      } else {
         if (keyframe != null && keyframe.getParent() != null) {
            if (keyframe.getParent() == hud.slotsLayout) {
               return hud.slotsVisible;
            }

            if (keyframe.getParent() == hud.heartsLayout) {
               return hud.heartsVisible;
            }

            if (keyframe.getParent() == hud.foodLayout) {
               return hud.foodVisible;
            }

            if (keyframe.getParent() == hud.expLayout) {
               return hud.expVisible;
            }

            if (keyframe.getParent() == hud.crosshairLayout) {
               return hud.crosshair;
            }

            if (keyframe.getParent() == hud.cursorLayout) {
               return hud.cursorVisible;
            }
         }

         if (sheetId != null) {
            String lower = sheetId.toLowerCase();
            if (lower.contains("slots")) {
               return hud.slotsVisible;
            }

            if (lower.contains("hearts")) {
               return hud.heartsVisible;
            }

            if (lower.contains("food")) {
               return hud.foodVisible;
            }

            if (lower.contains("exp") || lower.contains("xp")) {
               return hud.expVisible;
            }

            if (lower.contains("crosshair")) {
               return hud.crosshair;
            }

            if (lower.contains("cursor")) {
               return hud.cursorVisible;
            }
         }

         if (keyframe != null && keyframe.getParent() != null && keyframe.getParent().getId() != null) {
            String lowerx = keyframe.getParent().getId().toLowerCase();
            if (lowerx.contains("slots")) {
               return hud.slotsVisible;
            }

            if (lowerx.contains("hearts")) {
               return hud.heartsVisible;
            }

            if (lowerx.contains("food")) {
               return hud.foodVisible;
            }

            if (lowerx.contains("exp") || lowerx.contains("xp")) {
               return hud.expVisible;
            }

            if (lowerx.contains("crosshair")) {
               return hud.crosshair;
            }

            if (lowerx.contains("cursor")) {
               return hud.cursorVisible;
            }
         }

         return null;
      }
   }

   public void update() {
      super.update();
      if (this.visibleToggle != null && this.visibilityChannel != null) {
         this.visibleToggle.setValue(UIExperienceKeyframeFactory.getChannelValue(this.visibilityChannel, this.track.getValueTick(), true));
      }
   }

   public void render(UIContext context) {
      context.batcher.box((float)this.area.x, (float)this.area.y, (float)this.area.ex(), (float)this.area.ey(), -15461356);
      super.render(context);
   }
}
