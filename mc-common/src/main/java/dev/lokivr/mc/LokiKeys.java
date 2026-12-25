// ---------------------------------------------------------------------------
// LokiVR - version-agnostic key bindings.
// Declared in code (1.21.11 has no stable data-driven keybind registry for mods).
// NOTE 1.21.11: InputUtil.Type.KEYSYM + GLFW keycodes are unchanged since 1.20.
// Home on many keyboards collides with GLFW_KEY_HOME = 268.
// ---------------------------------------------------------------------------
package dev.lokivr.mc;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class LokiKeys {
    private LokiKeys() {}

    public static final String CATEGORY = "key.categories.lokivr";

    /** Opens/closes the camera + skeleton preview overlay (spec: Insert). */
    public static KeyBinding insertMenu;

    /** Returns to the Meta-Quest-style home shell (spec: Home). */
    public static KeyBinding homeMenu;

    /** Toggles VR: ON / VR: OFF in singleplayer. */
    public static KeyBinding toggleVr;

    /** Snap a photo from the current view (also available inside the Quest UI). */
    public static KeyBinding snapPhoto;

    /** Left arm trigger (break / punch / interact). */
    public static KeyBinding leftTrigger;

    /** Right arm trigger (place / grab / interact). */
    public static KeyBinding rightTrigger;

    public static void register() {
        insertMenu   = bind("insert_menu",   GLFW.GLFW_KEY_INSERT);
        homeMenu     = bind("home_menu",     GLFW.GLFW_KEY_HOME);
        toggleVr     = bind("toggle_vr",     GLFW.GLFW_KEY_F9);
        snapPhoto    = bind("snap_photo",    GLFW.GLFW_KEY_F2);
        leftTrigger  = bind("left_trigger",  GLFW.GLFW_KEY_LEFT_ALT);
        rightTrigger = bind("right_trigger", GLFW.GLFW_KEY_RIGHT_ALT);
    }

    private static KeyBinding bind(String id, int glfwKey) {
        return new KeyBinding(
                "key.lokivr." + id,
                InputUtil.Type.KEYSYM,
                glfwKey,
                CATEGORY);
    }
}
