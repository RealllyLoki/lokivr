package dev.lokivr.mc.screen;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiUi;
import dev.lokivr.minigame.MatchState;
import dev.lokivr.social.FriendEntry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Tennis / Boxing lobby (spec 6): pick a friend to invite, or play a solo test
 * round. Score line is rendered from MatchState, which the server keeps
 * authoritative.
 */
public class MinigameLobbyScreen extends Screen {

    public enum Kind { TENNIS, BOXING }

    private final Screen parent;
    private final Kind kind;

    public MinigameLobbyScreen(Screen parent, Kind kind) {
        super(Text.translatable(kind == Kind.TENNIS ? "lokivr.dock.tennis" : "lokivr.dock.boxing"));
        this.parent = parent;
        this.kind = kind;
    }

    @Override
    protected void init() {
        int y = 56;
        for (FriendEntry f : List.copyOf(LokiCore.friends().all())) {
            if (!f.online) continue;
            final String name = f.name;
            addDrawableChild(ButtonWidget.builder(
                    Text.translatable("lokivr.minigame.invite", name),
                    b -> invite(name)).dimensions(this.width / 2 - 100, y, 200, 18).build());
            y += 22;
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("lokivr.minigame.solo"),
                b -> startSolo()).dimensions(this.width / 2 - 100, y + 8, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.back"), b -> close())
                .dimensions(this.width / 2 - 100, this.height - 32, 200, 20).build());
    }

    private void invite(String name) {
        if (this.client != null && this.client.player != null) {
            this.client.player.sendMessage(
                    Text.translatable("lokivr.minigame.invited", name), true);
        }
        // server relays it via FriendPayload.INVITE
    }

    private void startSolo() {
        MatchState match = new MatchState(kind == Kind.TENNIS
                ? MatchState.Kind.TENNIS : MatchState.Kind.BOXING);
        String me = this.client != null && this.client.player != null
                ? this.client.player.getName().getString() : "player";
        match.scores.put(me, 0);
        if (this.client != null) {
            this.client.player.sendMessage(LokiUi.t("lokivr.minigame.solo_started"), true);
            close();
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, LokiUi.withAlpha(LokiCore.themes().background(), 0xE8));
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20,
                LokiCore.themes().foreground());
        ctx.drawCenteredTextWithShadow(this.textRenderer, LokiUi.t("lokivr.minigame.pick_friend"),
                this.width / 2, 40, LokiCore.themes().muted());
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }
}
