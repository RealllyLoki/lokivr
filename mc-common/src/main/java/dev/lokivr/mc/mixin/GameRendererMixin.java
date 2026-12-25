package dev.lokivr.mc.mixin;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiCapture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Camera effects + photo capture.
 *
 * TAIL of GameRenderer.render: the frame is complete, so this is the only place a
 * glReadPixels capture is guaranteed to hold the whole scene.
 *
 * NOTE 1.21.11: render(RenderTickCounter, boolean) replaced the old float
 * tickDelta parameter in 1.21. We keep the signature in one place so a future
 * change is a one-line fix.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void lokivr$afterFrame(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
        if (!LokiCapture.isPending()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        var fb = mc.getFramebuffer();
        if (fb == null) return;
        LokiCapture.readFramebuffer(fb.fbo, fb.textureWidth, fb.textureHeight);
    }
}
