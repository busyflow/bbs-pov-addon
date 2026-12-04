package Glaxium.POV.integration.mixin.minecraft;

import Glaxium.POV.actions.gui.CreativeInventoryTabs;
import Glaxium.POV.actions.gui.recording.GuiSnapshotCapture;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.fabricmc.fabric.impl.client.itemgroup.CreativeGuiExtensions;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({CreativeInventoryScreen.class})
public abstract class CreativeInventoryScreenPovMixin {
   @Shadow
   private static ItemGroup field_2896;
   @Shadow
   private float field_2890;
   @Shadow
   private TextFieldWidget field_2894;

   @Inject(
      method = {"handledScreenTick"},
      at = {@At("HEAD")}
   )
   private void bbsPov$captureCreativeState(CallbackInfo info) {
      TextFieldWidget box = this.field_2894;
      int selStart = 0;
      int selEnd = 0;
      if (box != null) {
         TextFieldWidgetPovAccessor access = (TextFieldWidgetPovAccessor)box;
         selStart = access.bbsPov$getSelectionStart();
         selEnd = access.bbsPov$getSelectionEnd();
      }

      int currentPage = 0;
      if (CreativeInventoryTabs.isForge()) {
         try {
            Field f = CreativeInventoryScreen.class.getDeclaredField("selectedPage");
            f.setAccessible(true);
            currentPage = f.getInt(this);
         } catch (Throwable var12) {
            try {
               Method m = CreativeInventoryScreen.class.getDeclaredMethod("getSelectedPage");
               m.setAccessible(true);
               currentPage = (Integer)m.invoke(this);
            } catch (Throwable var11) {
               try {
                  currentPage = ((CreativeGuiExtensions)(Object)this).fabric_currentPage();
               } catch (Throwable var10) {
               }
            }
         }
      } else {
         try {
            currentPage = ((CreativeGuiExtensions)(Object)this).fabric_currentPage();
         } catch (Throwable var9) {
         }
      }

      GuiSnapshotCapture.updateCreative(
         field_2896, this.field_2890, box == null ? "" : box.getText(), currentPage, box != null && box.isVisible() && box.isFocused(), selStart, selEnd
      );
   }

   @Inject(
      method = {"init"},
      at = {@At("RETURN")}
   )
   private void bbsPov$captureOnInit(CallbackInfo info) {
      this.bbsPov$captureCreativeState(info);
   }

   @Inject(
      method = {"render"},
      at = {@At("HEAD")}
   )
   private void bbsPov$captureOnRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo info) {
      this.bbsPov$captureCreativeState(info);
   }

   @Inject(
      method = {"removed"},
      at = {@At("HEAD")}
   )
   private void bbsPov$resetOnClose(CallbackInfo info) {
      GuiSnapshotCapture.resetCreative();
   }
}
