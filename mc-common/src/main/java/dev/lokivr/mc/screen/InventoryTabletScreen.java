package dev.lokivr.mc.screen;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiUi;
import dev.lokivr.render.HotbarArmAtlas;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * The inventory tablet (spec 6): when the player opens their inventory, a modern
 * tablet frame rises in front of them.
 *
 * It is drawn as a widget over the vanilla InventoryScreen rather than replacing
 * it: recipes, the player model and the crafting grid keep working exactly as
 * vanilla, which is what "no broken inventory" means in practice.
 */
public final class InventoryTabletScreen {

    private InventoryTabletScreen() {}

    private static double rise;    // 0..1 open animation, shared per frame

    public static void renderTablet(Screen screen, DrawContext ctx, int mouseX, int mouseY, float delta) {
        LokiConfig cfg = LokiCore.config();
        if (!cfg.tabletEnabled) return;

        rise = Math.min(1.0, rise + 0.08 * cfg.tabletAnimSpeed);
        double ease = dev.lokivr.util.Lerp.easeOutCubic(rise);

        int tw = (int) ((screen.width * 0.62) * cfg.tabletScale);
        int th = (int) ((screen.height * 0.72) * cfg.tabletScale);
        int tx = (screen.width - tw) / 2;
        int ty = (int) (screen.height - th - 20 * (1 - ease));

        // tablet shell
        int alpha = (int) (255 * cfg.tabletOpacity);
        ctx.fill(tx, ty, tx + tw, ty + th, LokiUi.withAlpha(LokiCore.themes().surface(), alpha));
        ctx.drawBorder(tx, ty, tw, th, LokiCore.themes().accent());
        ctx.drawBorder(tx + 3, ty + 3, tw - 6, th - 6, LokiUi.withAlpha(LokiCore.themes().muted(), 0xC0));

        // camera notch + home indicator, like a real tablet
        ctx.fill(tx + tw / 2 - 14, ty + 1, tx + tw / 2 + 14, ty + 5,
                LokiUi.withAlpha(LokiCore.themes().accent2(), 0xFF));
        ctx.fill(tx + tw / 2 - 26, ty + th - 6, tx + tw / 2 + 26, ty + th - 3,
                LokiUi.withAlpha(LokiCore.themes().foreground(), 0x80));

        // arm assignment strip: hotbar 1-9 -> right/left/both
        HotbarArmAtlas atlas = new HotbarArmAtlas(cfg);
        int slotW = 18;
        int startX = tx + 10;
        int stripY = ty + th - 34;
        for (int i = 0; i < 9; i++) {
            int x = startX + i * (slotW + 3);
            HotbarArmAtlas.Arm arm = atlas.armForSlot(i);
            int color = switch (arm) {
                case RIGHT -> LokiCore.themes().accent();
                case LEFT -> LokiCore.themes().accent2();
                case BOTH -> LokiCore.themes().foreground();
                case NONE -> LokiCore.themes().muted();
            };
            ctx.fill(x, stripY, x + slotW, stripY + 14, LokiUi.withAlpha(color, 0x80));
            ctx.drawText(screen.getTextRenderer(), Text.literal(String.valueOf(i + 1)),
                    x + 6, stripY + 3, LokiCore.themes().background(), false);
        }

        ctx.drawText(screen.getTextRenderer(), LokiUi.t("lokivr.tablet.arms"),
                startX, stripY - 12, LokiCore.themes().muted(), false);

        // quest dock shortcut: tablet -> shell
        ctx.drawText(screen.getTextRenderer(), LokiUi.t("lokivr.tablet.hint"),
                startX, ty + 8, LokiCore.themes().muted(), false);
    }

    public static void resetAnimation() { rise = 0; }

    /** Called by the mixin when the inventory closes, so the next open animates again. */
    public static void onClose() { resetAnimation(); }
}
