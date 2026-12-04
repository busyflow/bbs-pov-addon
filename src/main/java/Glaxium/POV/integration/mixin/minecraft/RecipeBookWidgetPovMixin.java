package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.actions.gui.recording.GuiSnapshotCapture;
import Glaxium.POV.integration.access.minecraft.RecipeBookResultsPovAccess;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.recipebook.RecipeBookGhostSlots;
import net.minecraft.client.gui.screen.recipebook.RecipeBookResults;
import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.client.gui.screen.recipebook.RecipeGroupButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.recipebook.ClientRecipeBook;
import net.minecraft.recipe.Recipe;
import net.minecraft.screen.AbstractRecipeScreenHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({RecipeBookWidget.class})
public abstract class RecipeBookWidgetPovMixin {
   @Shadow
   @Final
   private RecipeBookResults field_3086;
   @Shadow
   private boolean field_33679;
   @Shadow
   private TextFieldWidget field_3089;
   @Shadow
   private RecipeGroupButtonWidget field_3098;
   @Shadow
   @Final
   private List<RecipeGroupButtonWidget> field_3094;
   @Shadow
   @Final
   protected RecipeBookGhostSlots field_3092;
   @Shadow
   private ClientRecipeBook field_3096;
   @Shadow
   protected AbstractRecipeScreenHandler<?> field_3095;

   @Inject(
      method = {"render"},
      at = {@At("HEAD")}
   )
   private void bbsPov$captureRecipeBook(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo info) {
      int tab = 0;
      int visible = 0;
      if (this.field_3094 != null) {
         for (RecipeGroupButtonWidget button : this.field_3094) {
            if (button.visible) {
               if (button == this.field_3098) {
                  tab = visible;
                  break;
               }

               visible++;
            }
         }
      }

      Recipe<?> ghost = this.field_3092 == null ? null : this.field_3092.getRecipe();
      boolean filtering = this.field_3096 != null && this.field_3095 != null && this.field_3096.isFilteringCraftable(this.field_3095);
      int selStart = 0;
      int selEnd = 0;
      if (this.field_3089 != null) {
         TextFieldWidgetPovAccessor access = (TextFieldWidgetPovAccessor)(Object)this.field_3089;
         selStart = access.bbsPov$getSelectionStart();
         selEnd = access.bbsPov$getSelectionEnd();
      }

      GuiSnapshotCapture.updateRecipeBook(
         this.field_33679,
         this.field_3089 == null ? "" : this.field_3089.getText(),
         filtering,
         tab,
         ghost == null ? "" : ghost.getId().toString(),
         this.field_3089 != null && this.field_3089.isFocused(),
         selStart,
         selEnd
      );
   }

   @Inject(
      method = {"render"},
      at = {@At("RETURN")}
   )
   private void bbsPov$captureRecipePageAfterRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo info) {
      this.bbsPov$captureRecipePage();
   }

   @Inject(
      method = {"mouseClicked"},
      at = {@At("RETURN")}
   )
   private void bbsPov$unfocusRecipeButton(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> info) {
      this.bbsPov$captureRecipePage();
      if (Boolean.TRUE.equals(info.getReturnValue())) {
         GuiSnapshotCapture.updateRecipeButton(false);
      }
   }

   @Unique
   private void bbsPov$captureRecipePage() {
      if (this.field_3086 instanceof RecipeBookResultsPovAccess access) {
         GuiSnapshotCapture.updateRecipePage(access.bbsPov$getCurrentPage());
      }
   }
}
