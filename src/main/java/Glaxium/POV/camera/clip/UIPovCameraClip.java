package Glaxium.POV.camera.clip;

import java.util.List;
import java.util.function.Consumer;
import mchorse.bbs_mod.BBSSettings;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.base.BaseValue;
import mchorse.bbs_mod.ui.UIKeys;
import mchorse.bbs_mod.ui.film.IUIClipsDelegate;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.film.clips.UIClip;
import mchorse.bbs_mod.ui.film.controller.ReplayContextAction;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.context.UISimpleContextMenu;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.utils.icons.Icons;

public class UIPovCameraClip extends UIClip<PovCameraClip> {
   public UIButton selector;
   public UIToggle hands;
   public UIToggle hud;
   public UIToggle crosshair;
   public UIToggle gui;
   public UIToggle menu;
   public UIToggle bossBars;
   public UIToggle statusEffects;
   public UIToggle toasts;
   public UIToggle chat;
   public UIToggle screenEffects;
   public UIToggle vignette;
   public UIToggle cursor;
   public UIToggle headLook;
   public UIToggle blockOutline;
   public UITrackpad fov;

   public UIPovCameraClip(PovCameraClip clip, IUIClipsDelegate editor) {
      super(clip, editor);
   }

   protected void registerUI() {
      super.registerUI();
      this.selector = new UIButton(IKey.constant("Replay Source"), button -> {
         UIFilmPanel panel = (UIFilmPanel)this.getParent(UIFilmPanel.class);
         if (panel != null) {
            Film film = (Film)panel.getData();
            if (film == null) {
               return;
            }

            List<Replay> replays = film.replays.getList();
            int currentIndex = (Integer)((PovCameraClip)this.clip).selector.get();
            UISimpleContextMenu replayMenu = new UISimpleContextMenu();
            replayMenu.actions.scroll.scrollItemSize = 30;
            this.getContext().replaceContextMenu(menu -> {
               menu.custom(replayMenu);
               menu.autoKeys();
               menu.action(Icons.CLOSE, UIKeys.GENERAL_NONE, 16728153, () -> {
                  this.editClipValue(((PovCameraClip)this.clip).selector, value -> value.set(-1));
                  this.editClipValue(((PovCameraClip)this.clip).replayId, value -> value.set(""));
                  this.updateSelectorButton();
               });

               for (int i = 0; i < replays.size(); i++) {
                  int replayIndex = i;
                  Replay replay = replays.get(i);
                  String replayId = replay.getId();
                  String name = replay.getName();
                  if (name == null || name.isEmpty()) {
                     name = replayId;
                  }

                  boolean isSelected = replayId != null && !replayId.isEmpty()
                     ? replayId.equals(((PovCameraClip)this.clip).replayId.get()) || (((PovCameraClip)this.clip).replayId.get().isEmpty() && replayIndex == currentIndex)
                     : replayIndex == currentIndex;
                  int color = isSelected ? BBSSettings.primaryColor(0) : 0;
                  menu.action(new ReplayContextAction(replay, IKey.raw(name), () -> {
                     this.editClipValue(((PovCameraClip)this.clip).selector, value -> value.set(replayIndex));
                     this.editClipValue(((PovCameraClip)this.clip).replayId, value -> value.set(replayId == null ? "" : replayId));
                     this.updateSelectorButton();
                  }, color));
               }
            });
         }
      });
      this.selector.tooltip(IKey.constant("Choose the replay that supplies this POV clip"));
      this.hands = new UIToggle(
         IKey.constant("Hands"), toggle -> this.editClipValue(((PovCameraClip)this.clip).hands, value -> value.set(toggle.getValue()))
      );
      this.hands.tooltip(IKey.constant("Render this replay's POV hands. Click-selection and hand gizmos still require POV Camera Mode."));
      this.hud = new UIToggle(IKey.constant("HUD"), toggle -> this.editClipValue(((PovCameraClip)this.clip).hud, value -> value.set(toggle.getValue())));
      this.crosshair = new UIToggle(
         IKey.constant("Crosshair"), toggle -> this.editClipValue(((PovCameraClip)this.clip).crosshair, value -> value.set(toggle.getValue()))
      );
      this.crosshair.tooltip(IKey.constant("Render the replay's recorded crosshair independently from the HUD"));
      this.gui = new UIToggle(IKey.constant("GUI"), toggle -> this.editClipValue(((PovCameraClip)this.clip).gui, value -> value.set(toggle.getValue())));
      this.gui.tooltip(IKey.constant("Render recorded GUI screen actions"));
      this.menu = new UIToggle(
         IKey.constant("Menu"), toggle -> this.editClipValue(((PovCameraClip)this.clip).menu, value -> value.set(toggle.getValue()))
      );
      this.menu.tooltip(IKey.constant("Render recorded pause/overlay menu actions"));
      this.bossBars = new UIToggle(
         IKey.constant("Boss Bars"), toggle -> this.editClipValue(((PovCameraClip)this.clip).bossBars, value -> value.set(toggle.getValue()))
      );
      this.bossBars.tooltip(IKey.constant("Render recorded boss bar actions"));
      this.statusEffects = new UIToggle(
         IKey.constant("Status Effects"), toggle -> this.editClipValue(((PovCameraClip)this.clip).statusEffects, value -> value.set(toggle.getValue()))
      );
      this.statusEffects.tooltip(IKey.constant("Render recorded status effect HUD and visual effects"));
      this.toasts = new UIToggle(
         IKey.constant("Toasts"), toggle -> this.editClipValue(((PovCameraClip)this.clip).toasts, value -> value.set(toggle.getValue()))
      );
      this.toasts.tooltip(IKey.constant("Render recorded advancement and recipe toast actions"));
      this.chat = new UIToggle(
         IKey.constant("Chat"), toggle -> this.editClipValue(((PovCameraClip)this.clip).chat, value -> value.set(toggle.getValue()))
      );
      this.chat.tooltip(IKey.constant("Render recorded chat actions"));
      this.screenEffects = new UIToggle(
         IKey.constant("Screen Effects"), toggle -> this.editClipValue(((PovCameraClip)this.clip).screenEffects, value -> value.set(toggle.getValue()))
      );
      this.screenEffects.tooltip(IKey.constant("Render recorded screen effects (spyglass, portal, frost, etc.)"));
      this.vignette = new UIToggle(
         IKey.constant("Vignette"), toggle -> this.editClipValue(((PovCameraClip)this.clip).vignette, value -> value.set(toggle.getValue()))
      );
      this.vignette.tooltip(IKey.constant("Render the dark edge vignette screen effect (off by default)"));
      this.cursor = new UIToggle(
         IKey.constant("Cursor"), toggle -> this.editClipValue(((PovCameraClip)this.clip).cursor, value -> value.set(toggle.getValue()))
      );
      this.cursor.tooltip(IKey.constant("Render the recorded GUI cursor and its hover behavior"));
      this.headLook = new UIToggle(IKey.constant("Head Look"), toggle -> {
         this.editClipValue(((PovCameraClip)this.clip).headLook, value -> value.set(toggle.getValue()));
         if (this.blockOutline != null) {
            this.blockOutline.setEnabled(toggle.getValue());
         }

         if (this.fov != null) {
            this.fov.setEnabled(toggle.getValue());
         }
      });
      this.headLook.tooltip(IKey.constant("Use the replay's recorded head position and look direction for the camera"));
      this.blockOutline = new UIToggle(
         IKey.constant("Block Outline"), toggle -> this.editClipValue(((PovCameraClip)this.clip).blockOutline, value -> value.set(toggle.getValue()))
      );
      this.blockOutline.tooltip(IKey.constant("Show block outline when looking at a block in POV camera mode"));
      this.fov = new UITrackpad(value -> this.editClipValue(((PovCameraClip)this.clip).fov, field -> field.set(value.floatValue())));
      this.fov.limit(1.0, 180.0);
      this.fov.tooltip(IKey.constant("Camera field of view"));
   }

   private <T extends BaseValue> void editClipValue(T property, Consumer<T> consumer) {
      boolean[] appliedToThis = new boolean[]{false};
      this.editor.editMultiple(property, value -> {
         if (value == property) {
            appliedToThis[0] = true;
         }
         consumer.accept(value);
      });
      if (!appliedToThis[0]) {
         consumer.accept(property);
      }
   }

   private Film resolveFilm() {
      BaseValue parent = this.clip != null ? this.clip.getParent() : null;
      while (parent != null) {
         if (parent instanceof Film film) {
            return film;
         }
         parent = parent.getParent();
      }
      UIFilmPanel panel = (UIFilmPanel)this.getParent(UIFilmPanel.class);
      return panel != null ? (Film)panel.getData() : null;
   }

   private void updateSelectorButton() {
      if (this.selector != null) {
         Film film = this.resolveFilm();
         String label = "Replay Source";
         if (film != null) {
            Replay replay = PovCameraClips.resolveReplay(film, (PovCameraClip)this.clip);
            if (replay != null) {
               String name = replay.getName();
               if (name == null || name.isEmpty()) {
                  name = replay.getId();
               }

               label = name;
            }
         }

         this.selector.label = IKey.raw(label);
      }
   }

   protected void registerPanels() {
      super.registerPanels();
      this.panels.add(this.section(IKey.constant("Replay Source"), new UIElement[]{this.selector}));
      this.panels.add(this.section(IKey.constant("Camera"), new UIElement[]{this.headLook, this.blockOutline, this.fov}));
      this.panels
         .add(
            this.section(
               IKey.constant("POV Output"),
               new UIElement[]{
                  this.hands,
                  this.hud,
                  this.crosshair,
                  this.gui,
                  this.menu,
                  this.bossBars,
                  this.statusEffects,
                  this.toasts,
                  this.chat,
                  this.screenEffects,
                  this.vignette,
                  this.cursor
               }
            )
         );
   }

   public void fillData() {
      super.fillData();
      this.hands.setValue((Boolean)((PovCameraClip)this.clip).hands.get());
      this.hud.setValue((Boolean)((PovCameraClip)this.clip).hud.get());
      this.crosshair.setValue((Boolean)((PovCameraClip)this.clip).crosshair.get());
      this.gui.setValue((Boolean)((PovCameraClip)this.clip).gui.get());
      this.menu.setValue((Boolean)((PovCameraClip)this.clip).menu.get());
      this.bossBars.setValue((Boolean)((PovCameraClip)this.clip).bossBars.get());
      this.statusEffects.setValue((Boolean)((PovCameraClip)this.clip).statusEffects.get());
      this.toasts.setValue((Boolean)((PovCameraClip)this.clip).toasts.get());
      this.chat.setValue((Boolean)((PovCameraClip)this.clip).chat.get());
      this.screenEffects.setValue((Boolean)((PovCameraClip)this.clip).screenEffects.get());
      this.vignette.setValue((Boolean)((PovCameraClip)this.clip).vignette.get());
      this.cursor.setValue((Boolean)((PovCameraClip)this.clip).cursor.get());
      this.headLook.setValue((Boolean)((PovCameraClip)this.clip).headLook.get());
      this.blockOutline.setValue((Boolean)((PovCameraClip)this.clip).blockOutline.get());
      this.blockOutline.setEnabled((Boolean)((PovCameraClip)this.clip).headLook.get());
      this.updateSelectorButton();
      this.fov.setValue((double)((Float)((PovCameraClip)this.clip).fov.get()).floatValue());
      this.fov.setEnabled((Boolean)((PovCameraClip)this.clip).headLook.get());
   }
}
