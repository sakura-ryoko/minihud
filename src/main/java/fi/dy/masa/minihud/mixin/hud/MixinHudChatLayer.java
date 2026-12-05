package fi.dy.masa.minihud.mixin.hud;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.minihud.event.RenderHandler;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;

@Mixin(Hud.class)
public abstract class MixinHudChatLayer
{
    @Inject(method = "extractChat", at = @At("HEAD"))
    private void minihud$extractInfoBeforeChat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci)
    {
        RenderHandler.getInstance().minihud$extractInfoBeforeChat(GuiContext.fromGuiGraphics(graphics));
    }
}
