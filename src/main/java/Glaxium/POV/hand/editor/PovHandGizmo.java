package Glaxium.POV.hand.editor;

import Glaxium.POV.bodypart.PovBodyPartGizmoDrag;
import Glaxium.POV.hand.render.PovHandMatrices;
import Glaxium.POV.integration.access.bbs.UIFilmPanelPovAccess;
import Glaxium.POV.replay.PovReplaySettings;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.Supplier;
import mchorse.bbs_mod.camera.Camera;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.film.controller.UIFilmController;
import mchorse.bbs_mod.ui.framework.elements.input.UIPropTransform;
import mchorse.bbs_mod.ui.framework.elements.input.drag.TransformSpace;
import mchorse.bbs_mod.ui.framework.elements.utils.StencilMap;
import mchorse.bbs_mod.ui.utils.Area;
import mchorse.bbs_mod.ui.utils.Gizmo;
import mchorse.bbs_mod.ui.utils.GizmoDrag;
import mchorse.bbs_mod.utils.MatrixStackUtils;
import mchorse.bbs_mod.utils.pose.Transform;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

public final class PovHandGizmo {
   private PovHandGizmo() {
   }

   public static void captureVisual() {
      PovHandGizmo.Context context = getContext();
      if (context != null) {
         capture(context, null);
      }
   }

   public static void renderStencil(StencilMap stencilMap) {
      PovHandGizmo.Context context = getContext();
      if (context != null && stencilMap != null) {
         capture(context, stencilMap);
      }
   }

   public static UIPropTransform getTransform() {
      PovHandGizmo.Context context = getContext();
      return context == null ? null : context.transform;
   }

   public static GizmoDrag buildDrag(UIFilmPanel panel, UIPropTransform transformEditor, float transition) {
      if (panel != null
         && transformEditor != null
         && transformEditor.getTransform() != null
         && panel instanceof UIFilmPanelPovAccess access
         && access.bbsPov$getEditor() != null) {
         String bone = access.bbsPov$getEditor().getGizmoBone();
         if (bone != null && !bone.isBlank()) {
            Transform transform = transformEditor.getTransform();
            Transform baseline = transform.copy();
            Matrix4f captured = PovHandMatrices.getFull(bone);
            Matrix4f evaluated = PovHandMatrices.evaluateFull(bone, baseline, transform);
            if (evaluated != null) {
               captured = evaluated;
            }

            Camera camera = panel.getCamera();
            Area viewport = panel.preview.getViewport();
            Vector3d dragOrigin = captured == null ? new Vector3d(0.0, 0.0, -1.0) : new Vector3d(captured.getTranslation(new Vector3f()));
            GizmoDrag drag = new PovBodyPartGizmoDrag().setup(camera, viewport, dragOrigin);
            drag.view.identity();
            drag.cameraOrigin.set(0.0, 0.0, 0.0);
            drag.gizmoOrigin.set(dragOrigin);
            Matrix4f fallbackMatrix = captured == null ? new Matrix4f().translation(0.0F, 0.0F, -1.0F) : new Matrix4f(captured);
            Supplier<Matrix4f> matrix = () -> {
               Matrix4f value = PovHandMatrices.evaluateFull(bone, baseline, transform);
               return value == null ? new Matrix4f(fallbackMatrix) : value;
            };
            TransformSpace space = access.bbsPov$getEditor().keyframeEditor.getBoneSpace();
            Matrix3f displayedBasis = PovHandMatrices.getBasisForSpace(bone, space);
            Matrix3f globalBasis = PovHandMatrices.getGlobalBasis(bone);
            if (displayedBasis != null) {
               drag.gizmoWorldAxes.set(displayedBasis);
            }

            if (globalBasis != null) {
               drag.setGlobalAxes(globalBasis);
            }

            drag.setRotateAxes(GizmoDrag.computeRotateAxes(transform, matrix));
            drag.setJacobian(GizmoDrag.computeTranslateJacobian(transform, () -> matrix.get().getTranslation(new Vector3f())));
            drag.setFrameAxes(PovHandMatrices.getForSpace(bone, TransformSpace.LOCAL), PovHandMatrices.getForSpace(bone, TransformSpace.PARENT));
            return drag;
         }

         return null;
      }

      return null;
   }

   private static PovHandGizmo.Context getContext() {
      UIFilmPanel panel = PovReplaySettings.getFilmPanel();
      if (panel != null
         && panel.getController().getPovMode() == 6
         && panel instanceof UIFilmPanelPovAccess access
         && access.bbsPov$getEditor() != null
         && access.bbsPov$getEditor().isPoseGizmoSection()) {
         UIPropTransform transform = access.bbsPov$getEditor().getHandGizmoTransform();
         String selected = access.bbsPov$getEditor().getGizmoBone();
         if (transform != null && selected != null && !selected.isBlank()) {
            TransformSpace space = access.bbsPov$getEditor().keyframeEditor.getBoneSpace();
            Matrix4f bone = PovHandMatrices.getForSpace(selected, space);
            return bone == null ? null : new PovHandGizmo.Context(panel.getController(), transform, bone, space);
         }

         return null;
      }

      return null;
   }

   private static void capture(PovHandGizmo.Context context, StencilMap stencilMap) {
      RenderSystem.getModelViewStack().push();
      RenderSystem.getModelViewStack().loadIdentity();
      RenderSystem.applyModelViewMatrix();

      try {
         MatrixStack matrices = new MatrixStack();
         MatrixStackUtils.multiply(matrices, context.bone);
         Gizmo.INSTANCE.trackGesture(context.transform != null ? context.transform.getGesture() : null);
         Gizmo.INSTANCE.reorientForSpace(matrices, context.space, null, null);
         if (stencilMap == null) {
            Gizmo.INSTANCE.captureVisual(matrices);
         } else {
            Gizmo.INSTANCE.renderStencil(matrices);
         }
      } finally {
         RenderSystem.getModelViewStack().pop();
         RenderSystem.applyModelViewMatrix();
      }
   }

   private static record Context(UIFilmController controller, UIPropTransform transform, Matrix4f bone, TransformSpace space) {
   }
}
