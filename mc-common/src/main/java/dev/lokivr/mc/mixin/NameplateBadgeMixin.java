package dev.lokivr.mc.mixin;

import dev.lokivr.mc.LokiClientNet;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VR badge next to a player's nameplate (spec 5/9).
 *
 * We append a small chip to the label *text* instead of drawing a second quad:
 * that way the badge follows the same billboard transform, occlusion and scaling
 * as the name, and it works in every render path (solid, translucent, shadow).
 *
 * NOTE 1.21.11: EntityRenderer.renderLabelIfPresent(Entity, Text, MatrixStack,
 * VertexConsumerProvider, int, float) is unchanged since 1.20. Injecting at HEAD
 * with cancellable=true lets us hand vanilla a *modified* Text and return - the
 * cheapest possible hook (one text build, no extra draw calls).
 */
@Mixin(EntityRenderer.class)
public abstract class NameplateBadgeMixin {

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void lokivr$badge(Entity entity, Text text, MatrixStack matrices,
                              net.minecraft.client.render.VertexConsumerProvider vertexConsumers,
                              int light, float tickDelta, CallbackInfo ci) {
        if (!(entity instanceof AbstractClientPlayerEntity player)) return;
        if (!LokiClientNet.isVrPlayer(player)) return;

        // Re-dispatch to the vanilla implementation with the badge appended.
        // The glyph itself is a translation key, so a language pack can swap it.
        EntityRenderer<Entity> self = (EntityRenderer<Entity>) (Object) this;
        self.renderLabelIfPresent(entity,
                Text.empty().append(text).append(" ").append(Text.translatable("lokivr.badge.glyph")),
                matrices, vertexConsumers, light, tickDelta);
        ci.cancel();
    }
}
