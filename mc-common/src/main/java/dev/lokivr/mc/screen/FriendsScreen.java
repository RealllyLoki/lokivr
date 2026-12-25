package dev.lokivr.mc.screen;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiUi;
import dev.lokivr.social.FriendEntry;
import dev.lokivr.social.FriendRequest;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Friend list + requests (spec 4).
 *
 * Row: name | status (VR: ON/OFF, offline) | quick actions (tennis, boxing, backrooms,
 * remove). Requests appear above the list with accept/decline.
 */
public class FriendsScreen extends Screen {

    private final Screen parent;
    private int rowY;

    public FriendsScreen(Screen parent) {
        super(Text.translatable("lokivr.friends.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int y = 60;

        for (FriendRequest r : List.copyOf(LokiCore.friends().requests())) {
            if (!r.incoming()) continue;
            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("lokivr.friends.accept", r.fromName()),
                    b -> {
                        LokiCore.friends().accept(r.from());
                        LokiCore.friends().save();
                        clearAndInit();
                    }).dimensions(this.width / 2 - 110, y, 100, 18).build());
            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("lokivr.friends.decline"),
                    b -> {
                        LokiCore.friends().decline(r.from());
                        clearAndInit();
                    }).dimensions(this.width / 2 + 10, y, 100, 18).build());
            y += 22;
        }

        for (FriendEntry f : List.copyOf(LokiCore.friends().all())) {
            int fx = this.width / 2 - 160;
            int fy = y;
            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("lokivr.dock.tennis"),
                    b -> invite(f, "tennis")).dimensions(fx + 190, fy, 46, 16).build());
            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("lokivr.dock.boxing"),
                    b -> invite(f, "boxing")).dimensions(fx + 240, fy, 46, 16).build());
            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("lokivr.friends.remove"),
                    b -> {
                        LokiCore.friends().remove(f.uuid);
                        LokiCore.friends().save();
                        clearAndInit();
                    }).dimensions(fx + 290, fy, 46, 16).build());
            y += 20;
            rowY = y;
        }

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(this.width / 2 - 50, this.height - 32, 100, 20).build());
    }

    private void invite(FriendEntry f, String game) {
        // The actual send happens over FriendPayload.INVITE in LokiClientNet.
        if (this.client != null && this.client.player != null) {
            this.client.player.sendMessage(
                    Text.translatable("lokivr.friends.invited", f.name, Text.translatable("lokivr.dock." + game)), true);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, LokiUi.withAlpha(LokiCore.themes().background(), 0xE0));
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20,
                LokiCore.themes().foreground());

        int y = 60;
        List<FriendEntry> all = List.copyOf(LokiCore.friends().all());
        for (FriendEntry f : all) {
            int fx = this.width / 2 - 160;
            ctx.drawText(this.textRenderer, Text.literal(f.name), fx, y + 4,
                    LokiCore.themes().foreground(), false);
            ctx.drawText(this.textRenderer, LokiUi.t(f.statusKey()), fx + 90, y + 4,
                    f.online ? LokiCore.themes().accent2() : LokiCore.themes().muted(), false);
            if (f.vrEnabled) LokiUi.vrBadge(ctx, fx + 168, y + 2, 12);
            y += 20;
        }
        if (all.isEmpty()) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, LokiUi.t("lokivr.friends.empty"),
                    this.width / 2, this.height / 2, LokiCore.themes().muted());
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }
}
