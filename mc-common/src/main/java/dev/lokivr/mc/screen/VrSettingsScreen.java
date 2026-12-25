package dev.lokivr.mc.screen;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiUi;
import dev.lokivr.theme.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Vivecraft-style smooth settings menu (spec 8).
 *
 * Left: categories. Right: the controls for the selected category. Every control
 * writes straight into LokiConfig and saves on close, so there is no "apply"
 * button to forget. Nothing is hardcoded text: labels are translation keys.
 */
public class VrSettingsScreen extends Screen {

    private static final String[] CATEGORIES = {
            "lokivr.settings.cat.vr",
            "lokivr.settings.cat.tablet",
            "lokivr.settings.cat.hotbar",
            "lokivr.settings.cat.physics",
            "lokivr.settings.cat.tracking",
            "lokivr.settings.cat.camera",
            "lokivr.settings.cat.hands",
            "lokivr.settings.cat.calibration",
    };

    private final Screen parent;
    private int selected;
    private int catX, catY, catW, catH;
    private final List<ButtonWidget> controls = new ArrayList<>();

    public VrSettingsScreen(Screen parent) {
        super(Text.translatable("lokivr.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        catX = 16;
        catY = 44;
        catW = 150;
        catH = this.height - 70;
        rebuildControls();
    }

    private void rebuildControls() {
        controls.forEach(this::remove);
        controls.clear();
        LokiConfig cfg = LokiCore.config();
        int x = catX + catW + 24;
        int y = catY;
        int w = Math.min(this.width - x - 24, 260);

        switch (selected) {
            case 0 -> {   // VR status + shell
                controls.add(addButton(x, y, w, 20,
                        LokiUi.t(LokiCore.state().vrEnabled() ? "lokivr.hud.vr_on" : "lokivr.hud.vr_off"),
                        b -> {
                            LokiCore.state().toggleVr();
                            cfg.vrEnabled = LokiCore.state().vrEnabled();
                            b.setMessage(LokiUi.t(LokiCore.state().vrEnabled()
                                    ? "lokivr.hud.vr_on" : "lokivr.hud.vr_off"));
                        }));
                y += 24;
                controls.add(addToggle(x, y, w, "lokivr.settings.mirror", cfg.mirrorVisible,
                        v -> cfg.mirrorVisible = v));
            }
            case 1 -> {   // tablet
                controls.add(addToggle(x, y, w, "lokivr.settings.tablet_enabled", cfg.tabletEnabled,
                        v -> cfg.tabletEnabled = v));
                y += 24;
                controls.add(addSlider(x, y, w, "lokivr.settings.tablet_opacity", cfg.tabletOpacity, 0.3, 1.0,
                        v -> cfg.tabletOpacity = v));
                y += 24;
                controls.add(addSlider(x, y, w, "lokivr.settings.tablet_scale", cfg.tabletScale, 0.6, 1.6,
                        v -> cfg.tabletScale = v));
            }
            case 2 -> {   // hotbar -> arm
                for (int i = 0; i < 9 && y + 20 < this.height - 30; i++) {
                    final int slot = i;
                    String arm = cfg.hotbarArms.get(slot);
                    controls.add(addButton(x, y, w, 18,
                            Text.translatable("lokivr.settings.slot", slot + 1,
                                    Text.translatable("lokivr.arm." + arm.toLowerCase())),
                            b -> {
                                cfg.hotbarArms.set(slot, LokiCore.config().hotbarArms.get(slot).equals("RIGHT")
                                        ? "LEFT" : cfg.hotbarArms.get(slot).equals("LEFT") ? "BOTH"
                                        : cfg.hotbarArms.get(slot).equals("BOTH") ? "NONE" : "RIGHT");
                                b.setMessage(Text.translatable("lokivr.settings.slot", slot + 1,
                                        Text.translatable("lokivr.arm." + cfg.hotbarArms.get(slot).toLowerCase())));
                            }));
                    y += 20;
                }
            }
            case 3 -> {   // grab / throw / gorilla / backrooms
                controls.add(addSlider(x, y, w, "lokivr.settings.throw_power", cfg.throwPower, 0.4, 3.0,
                        v -> cfg.throwPower = v));
                y += 24;
                controls.add(addSlider(x, y, w, "lokivr.settings.grab_reach", cfg.grabReach, 1.0, 6.0,
                        v -> cfg.grabReach = v));
                y += 24;
                controls.add(addSlider(x, y, w, "lokivr.settings.push_strength", cfg.pushStrength, 0.5, 8.0,
                        v -> cfg.pushStrength = v));
                y += 24;
                controls.add(addSlider(x, y, w, "lokivr.settings.horror", cfg.horrorIntensity, 0.0, 1.0,
                        v -> cfg.horrorIntensity = v));
            }
            case 4 -> {   // tracking protocol
                controls.add(addButton(x, y, w, 20,
                        Text.translatable("lokivr.settings.transport",
                                Text.translatable("lokivr.transport." + cfg.tracking.transport)),
                        b -> {
                            cfg.tracking.transport = switch (cfg.tracking.transport) {
                                case "websocket" -> "udp";
                                case "udp" -> "openxr";
                                default -> "websocket";
                            };
                            LokiCore.tracking().start();
                            b.setMessage(Text.translatable("lokivr.settings.transport",
                                    Text.translatable("lokivr.transport." + cfg.tracking.transport)));
                        }));
                y += 24;
                controls.add(addSlider(x, y, w, "lokivr.settings.smoothing", cfg.tracking.smoothDamping, 0.0, 1.0,
                        v -> cfg.tracking.smoothDamping = v));
            }
            case 5 -> {   // camera & skeleton
                controls.add(addToggle(x, y, w, "lokivr.settings.show_skeleton", cfg.showSkeleton,
                        v -> cfg.showSkeleton = v));
                y += 24;
                controls.add(addToggle(x, y, w, "lokivr.settings.show_joints", cfg.showJoints,
                        v -> cfg.showJoints = v));
                y += 24;
                controls.add(addToggle(x, y, w, "lokivr.settings.show_bones", cfg.showBones,
                        v -> cfg.showBones = v));
            }
            case 6 -> {   // hands
                controls.add(addSlider(x, y, w, "lokivr.settings.sensitivity", cfg.sensitivity, 0.2, 3.0,
                        v -> cfg.sensitivity = v));
                y += 24;
                controls.add(addToggle(x, y, w, "lokivr.settings.smooth_rotation", cfg.smoothRotation,
                        v -> cfg.smoothRotation = v));
            }
            default -> {  // calibration
                controls.add(addButton(x, y, w, 20, LokiUi.t("lokivr.settings.recenter"), b -> {
                    LokiCore.tracking().reset();
                    if (this.client != null && this.client.player != null) {
                        this.client.player.sendMessage(LokiUi.t("lokivr.settings.recentered"), true);
                    }
                }));
                y += 24;
                controls.add(addButton(x, y, w, 20, LokiUi.t("lokivr.settings.reset_config"), b -> {
                    // resets to defaults but does NOT delete photos/friends
                    LokiConfig fresh = new LokiConfig();
                    fresh.apply(new LokiConfig().toMap());
                    LokiCore.config().apply(fresh.toMap());
                    LokiCore.config().save();
                    rebuildControls();
                }));
            }
        }
        // theme row is always visible at the bottom of the right column
        controls.add(addButton(x, this.height - 50, w, 20,
                Text.translatable("lokivr.settings.theme", LokiUi.t(LokiCore.themes().current().translationKey)),
                b -> {
                    Theme next = LokiCore.themes().current().next();
                    LokiCore.themes().request(next, LokiCore.config().themeFadeMs);
                    LokiCore.config().theme = next.id;
                    b.setMessage(Text.translatable("lokivr.settings.theme", LokiUi.t(next.translationKey)));
                }));
    }

    private ButtonWidget addButton(int x, int y, int w, int h, Text label,
                                   ButtonWidget.PressAction action) {
        ButtonWidget b = ButtonWidget.builder(label, action).dimensions(x, y, w, h).build();
        addDrawableChild(b);
        return b;
    }

    private ButtonWidget addToggle(int x, int y, int w, String key, boolean value,
                                   java.util.function.Consumer<Boolean> setter) {
        boolean[] state = {value};
        Text label = toggleLabel(key, state[0]);
        return addButton(x, y, w, 20, label, b -> {
            state[0] = !state[0];
            setter.accept(state[0]);
            b.setMessage(toggleLabel(key, state[0]));
        });
    }

    /** "<label>: On" / "<label>: Off" - the label itself is always a translation key. */
    private static Text toggleLabel(String key, boolean on) {
        return Text.translatable(key).append(Text.literal(": "))
                .append(Text.translatable(on ? "lokivr.common.on" : "lokivr.common.off"));
    }

    private SliderWidget addSlider(int x, int y, int w, String key, double value,
                                   double min, double max, java.util.function.DoubleConsumer setter) {
        double t = (value - min) / (max - min);
        SliderWidget s = new SliderWidget(x, y, w, 20, Text.empty(), t) {
            @Override
            protected void updateMessage() {
                setMessage(Text.translatable(key, String.format("%.2f", min + (max - min) * this.value)));
            }

            @Override
            protected void applyValue() {
                setter.accept(min + (max - min) * this.value);
            }
        };
        s.updateMessage();
        addDrawableChild(s);
        return s;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, LokiUi.withAlpha(LokiCore.themes().background(), 0xE8));
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 16,
                LokiCore.themes().foreground());

        LokiUi.glassPanel(ctx, catX - 8, catY - 8, catW + 16, catH + 16, 12);
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = catY + i * 22;
            boolean sel = i == selected;
            int bg = sel ? LokiUi.withAlpha(LokiCore.themes().accent(), 0x70)
                    : LokiUi.withAlpha(LokiCore.themes().surface(), 0x60);
            ctx.fill(catX, y, catX + catW, y + 20, bg);
            ctx.drawText(this.textRenderer, LokiUi.t(CATEGORIES[i]), catX + 8, y + 6,
                    sel ? LokiCore.themes().foreground() : LokiCore.themes().muted(), false);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = catY + i * 22;
            if (LokiUi.inside(mouseX, mouseY, catX, y, catW, 20)) {
                selected = i;
                rebuildControls();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        LokiCore.config().save();
        if (this.client != null) this.client.setScreen(parent);
    }
}
