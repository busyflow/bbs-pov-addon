package Glaxium.POV.playback.sound;

import Glaxium.POV.config.PovSettings;
import Glaxium.POV.editor.UIPovHandEditor;
import Glaxium.POV.integration.access.bbs.FilmsPovAccess;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import Glaxium.POV.render.PovViewportMetrics;
import Glaxium.POV.replay.PovReplaySettings;
import java.util.List;
import java.util.Map;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.film.replays.ReplayKeyframes;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.utils.interps.Lerps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

public final class PovReplaySoundManager {
   private static int lastPlayingFilmTick = Integer.MIN_VALUE;

   private PovReplaySoundManager() {
   }

   public static void tick() {
      if (!UIPovHandEditor.isActive() && PovSettings.isSoundsEnabled()) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.world != null && client.getSoundManager() != null) {
            BaseFilmController world = activeWorldController();
            UIFilmPanel panel = PovViewportMetrics.resolveFilmPanel();
            if (panel == null) {
               panel = PovReplaySettings.getFilmPanel();
            }

            Film film;
            int cursor;
            boolean playing;
            Map<String, IEntity> entities;
            if (world != null) {
               film = world.film;
               cursor = world.getTick();
               playing = !world.paused;
               entities = world.getEntities();
            } else {
               if (panel == null || panel.getData() == null || panel.getController() == null) {
                  lastPlayingFilmTick = Integer.MIN_VALUE;
                  ReplayFootstepHelper.clear();
                  ReplayActionSoundHelper.clear();
                  return;
               }

               film = (Film)panel.getData();
               cursor = panel.getCursor();
               playing = panel.getController().isPlaying();
               entities = panel.getController().getEntities();
            }

            if (film != null && entities != null) {
               if (!playing) {
                  lastPlayingFilmTick = Integer.MIN_VALUE;
                  ReplayFootstepHelper.clear();
                  ReplayActionSoundHelper.clear();
               } else if (cursor != lastPlayingFilmTick) {
                  lastPlayingFilmTick = cursor;
                  List replays = film.replays.getList();

                  for (int replayIndex = 0; replayIndex < replays.size(); replayIndex++) {
                     Replay replay = (Replay)replays.get(replayIndex);
                     ReplayKeyframes replayTick = replay.keyframes;
                     if (replayTick instanceof ReplayKeyframesPovAccess) {
                        ReplayKeyframesPovAccess access = (ReplayKeyframesPovAccess)replayTick;
                        float replayTickx = (float)replay.getTick(cursor);
                        IEntity entity = entities.get(replay.getId());
                        Vec3d origin;
                        if (entity != null) {
                           origin = lerpPos(entity, 1.0F);
                        } else if (replay.keyframes == null || replay.keyframes.x.isEmpty() && replay.keyframes.y.isEmpty() && replay.keyframes.z.isEmpty()) {
                           if (client.player != null) {
                              origin = client.player.getPos();
                           } else {
                              if (client.cameraEntity == null) {
                                 continue;
                              }

                              origin = client.cameraEntity.getPos();
                           }
                        } else {
                           origin = new Vec3d(
                              (Double)replay.keyframes.x.interpolate(replayTickx, 0.0),
                              (Double)replay.keyframes.y.interpolate(replayTickx, 0.0),
                              (Double)replay.keyframes.z.interpolate(replayTickx, 0.0)
                           );
                        }

                        ReplayFootstepHelper.tick(client, replay, entity, origin, cursor);
                        ReplayActionSoundHelper.tick(client, replay, entity, access, origin, replayTickx, cursor);
                     }
                  }
               }
            }
         }
      }
   }

   private static Vec3d lerpPos(IEntity entity, float tickDelta) {
      return new Vec3d(
         Lerps.lerp(entity.getPrevX(), entity.getX(), (double)tickDelta),
         Lerps.lerp(entity.getPrevY(), entity.getY(), (double)tickDelta),
         Lerps.lerp(entity.getPrevZ(), entity.getZ(), (double)tickDelta)
      );
   }

   private static BaseFilmController activeWorldController() {
      List<BaseFilmController> controllers = ((FilmsPovAccess)BBSModClient.getFilms()).bbsPov$getControllers();
      if (controllers != null && !controllers.isEmpty()) {
         for (int i = controllers.size() - 1; i >= 0; i--) {
            BaseFilmController controller = controllers.get(i);
            if (controller != null && !controller.hasFinished()) {
               return controller;
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
