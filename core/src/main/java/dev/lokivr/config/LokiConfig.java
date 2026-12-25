package dev.lokivr.config;

import dev.lokivr.util.Json;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persisted user settings (config.json). Flat, human-editable, no Gson.
 *
 * Load is forgiving: a missing key falls back to the default, a corrupt file is
 * backed up as config.json.broken and recreated. Never crashes the game on boot.
 */
public final class LokiConfig {

    // --- files
    public Path configPath = Path.of("config", "lokivr", "config.json");
    public Path mediaDir   = Path.of("config", "lokivr", "photos");

    // --- appearance
    public String theme = "horizon_glass";     // monochrome | horizon_glass | backrooms_amber
    public double themeFadeMs = 250;
    public double uiScale = 1.0;
    public boolean smoothRotation = true;
    public double sensitivity = 1.0;

    // --- VR / shell
    public boolean vrEnabled = true;
    public boolean questShellOnJoin = false;
    public boolean mirrorVisible = true;
    public double mirrorScale = 1.0;
    public String openLinksIn = "external";   // external | overlay

    // --- insert overlay / camera
    public boolean insertOverlay = true;
    public double overlayHeightFraction = 0.34;
    public String overlayPosition = "bottom"; // bottom | top | left | right
    public boolean showSkeleton = true;
    public boolean showCameraFeed = true;
    public boolean showJoints = true;
    public boolean showBones = true;

    // --- tablet
    public boolean tabletEnabled = true;
    public double tabletScale = 1.0;
    public double tabletOpacity = 0.92;
    public double tabletAnimSpeed = 1.0;
    public boolean tabletShowLeftArm = true;
    public boolean tabletShowRightArm = true;

    // --- hotbar -> arm assignment: 9 slots, RIGHT/LEFT/BOTH/NONE
    public List<String> hotbarArms = new ArrayList<>(List.of(
            "RIGHT", "RIGHT", "LEFT", "BOTH", "LEFT",
            "RIGHT", "BOTH", "LEFT", "RIGHT"));

    // --- grab & throw
    public boolean grabEnabled = true;
    public double grabReach = 2.6;
    public double grabSmoothing = 0.55;
    public double throwPower = 1.35;
    public double maxThrowSpeed = 22.0;
    public boolean allowGrabPlayers = true;
    public boolean allowGrabEntities = true;
    public boolean allowGrabBlocks = true;

    // --- gorilla tag movement
    public boolean gorillaEnabled = true;
    public double pushStrength = 3.4;
    public double jumpBoost = 2.1;
    public double friction = 1.8;
    public double climbFactor = 0.35;
    public double maxSpeed = 18.0;

    // --- backrooms / chaser / horror
    public boolean backroomsEnabled = true;
    public long backroomsSeed = 0L;            // 0 = random per round
    public double chaserSpeed = 3.1;
    public double chaserSightRange = 18.0;
    public double chaserSightAngle = 70.0;
    public double horrorIntensity = 0.6;       // 0..1
    public boolean horrorShake = true;
    public boolean horrorVignette = true;
    public boolean horrorSound = true;

    // --- tracking / protocol
    public Tracking tracking = new Tracking();

    // --- media
    public Media media = new Media();

    // --- backrooms world gen
    public Backrooms backrooms = new Backrooms();

    // =====================================================================
    public static final class Tracking {
        public String transport = "websocket";   // openxr | websocket | udp
        public String wsUrl = "ws://127.0.0.1:8765/lokivr";
        public int udpPort = 8766;
        public String bindAddress = "127.0.0.1";
        public double minCutoff = 1.2;           // One-Euro
        public double beta = 0.02;
        public double smoothDamping = 0.35;
        public int staleAfterMs = 250;
        public boolean leftHanded = false;
    }

    public static final class Media {
        public int maxPhotos = 200;
        public int photoMaxWidth = 1920;
        public String wallpaperSlot = "";        // file name of the selected photo
    }

    public static final class Backrooms {
        public int corridorWidth = 3;
        public int roomSizeMin = 5;
        public int roomSizeMax = 11;
        public int loopChancePercent = 22;
        public int lightLevel = 7;
    }

    // =====================================================================
    public static LokiConfig loadOrCreate() {
        LokiConfig c = new LokiConfig();
        try {
            Path p = c.configPath;
            if (!Files.exists(p)) {
                c.save();
                return c;
            }
            String text = Files.readString(p, StandardCharsets.UTF_8);
            c.apply(Json.parseObject(text));
        } catch (Exception e) {
            // keep the broken file for the user, start clean
            try {
                Files.move(c.configPath, c.configPath.resolveSibling("config.json.broken"),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) { }
            c.save();
        }
        return c;
    }

    @SuppressWarnings("unchecked")
    public void apply(Map<String, Object> m) {
        theme = str(m, "theme", theme);
        themeFadeMs = dbl(m, "themeFadeMs", themeFadeMs);
        uiScale = dbl(m, "uiScale", uiScale);
        smoothRotation = bool(m, "smoothRotation", smoothRotation);
        sensitivity = dbl(m, "sensitivity", sensitivity);

        vrEnabled = bool(m, "vrEnabled", vrEnabled);
        questShellOnJoin = bool(m, "questShellOnJoin", questShellOnJoin);
        mirrorVisible = bool(m, "mirrorVisible", mirrorVisible);
        mirrorScale = dbl(m, "mirrorScale", mirrorScale);
        openLinksIn = str(m, "openLinksIn", openLinksIn);

        insertOverlay = bool(m, "insertOverlay", insertOverlay);
        overlayHeightFraction = dbl(m, "overlayHeightFraction", overlayHeightFraction);
        overlayPosition = str(m, "overlayPosition", overlayPosition);
        showSkeleton = bool(m, "showSkeleton", showSkeleton);
        showCameraFeed = bool(m, "showCameraFeed", showCameraFeed);
        showJoints = bool(m, "showJoints", showJoints);
        showBones = bool(m, "showBones", showBones);

        tabletEnabled = bool(m, "tabletEnabled", tabletEnabled);
        tabletScale = dbl(m, "tabletScale", tabletScale);
        tabletOpacity = dbl(m, "tabletOpacity", tabletOpacity);
        tabletAnimSpeed = dbl(m, "tabletAnimSpeed", tabletAnimSpeed);
        tabletShowLeftArm = bool(m, "tabletShowLeftArm", tabletShowLeftArm);
        tabletShowRightArm = bool(m, "tabletShowRightArm", tabletShowRightArm);

        if (m.get("hotbarArms") instanceof List<?> l && l.size() == 9) {
            hotbarArms = new ArrayList<>();
            for (Object o : l) hotbarArms.add(String.valueOf(o).toUpperCase());
        }

        grabEnabled = bool(m, "grabEnabled", grabEnabled);
        grabReach = dbl(m, "grabReach", grabReach);
        grabSmoothing = dbl(m, "grabSmoothing", grabSmoothing);
        throwPower = dbl(m, "throwPower", throwPower);
        maxThrowSpeed = dbl(m, "maxThrowSpeed", maxThrowSpeed);
        allowGrabPlayers = bool(m, "allowGrabPlayers", allowGrabPlayers);
        allowGrabEntities = bool(m, "allowGrabEntities", allowGrabEntities);
        allowGrabBlocks = bool(m, "allowGrabBlocks", allowGrabBlocks);

        gorillaEnabled = bool(m, "gorillaEnabled", gorillaEnabled);
        pushStrength = dbl(m, "pushStrength", pushStrength);
        jumpBoost = dbl(m, "jumpBoost", jumpBoost);
        friction = dbl(m, "friction", friction);
        climbFactor = dbl(m, "climbFactor", climbFactor);
        maxSpeed = dbl(m, "maxSpeed", maxSpeed);

        backroomsEnabled = bool(m, "backroomsEnabled", backroomsEnabled);
        backroomsSeed = (long) dbl(m, "backroomsSeed", backroomsSeed);
        chaserSpeed = dbl(m, "chaserSpeed", chaserSpeed);
        chaserSightRange = dbl(m, "chaserSightRange", chaserSightRange);
        chaserSightAngle = dbl(m, "chaserSightAngle", chaserSightAngle);
        horrorIntensity = dbl(m, "horrorIntensity", horrorIntensity);
        horrorShake = bool(m, "horrorShake", horrorShake);
        horrorVignette = bool(m, "horrorVignette", horrorVignette);
        horrorSound = bool(m, "horrorSound", horrorSound);

        if (m.get("tracking") instanceof Map<?, ?> t) {
            Map<String, Object> tm = (Map<String, Object>) t;
            tracking.transport = str(tm, "transport", tracking.transport);
            tracking.wsUrl = str(tm, "wsUrl", tracking.wsUrl);
            tracking.udpPort = (int) dbl(tm, "udpPort", tracking.udpPort);
            tracking.bindAddress = str(tm, "bindAddress", tracking.bindAddress);
            tracking.minCutoff = dbl(tm, "minCutoff", tracking.minCutoff);
            tracking.beta = dbl(tm, "beta", tracking.beta);
            tracking.smoothDamping = dbl(tm, "smoothDamping", tracking.smoothDamping);
            tracking.staleAfterMs = (int) dbl(tm, "staleAfterMs", tracking.staleAfterMs);
            tracking.leftHanded = bool(tm, "leftHanded", tracking.leftHanded);
        }
        if (m.get("media") instanceof Map<?, ?> mm) {
            Map<String, Object> x = (Map<String, Object>) mm;
            media.maxPhotos = (int) dbl(x, "maxPhotos", media.maxPhotos);
            media.photoMaxWidth = (int) dbl(x, "photoMaxWidth", media.photoMaxWidth);
            media.wallpaperSlot = str(x, "wallpaperSlot", media.wallpaperSlot);
        }
        if (m.get("backrooms") instanceof Map<?, ?> bm) {
            Map<String, Object> x = (Map<String, Object>) bm;
            backrooms.corridorWidth = (int) dbl(x, "corridorWidth", backrooms.corridorWidth);
            backrooms.roomSizeMin = (int) dbl(x, "roomSizeMin", backrooms.roomSizeMin);
            backrooms.roomSizeMax = (int) dbl(x, "roomSizeMax", backrooms.roomSizeMax);
            backrooms.loopChancePercent = (int) dbl(x, "loopChancePercent", backrooms.loopChancePercent);
            backrooms.lightLevel = (int) dbl(x, "lightLevel", backrooms.lightLevel);
        }
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("theme", theme);
        m.put("themeFadeMs", themeFadeMs);
        m.put("uiScale", uiScale);
        m.put("smoothRotation", smoothRotation);
        m.put("sensitivity", sensitivity);
        m.put("vrEnabled", vrEnabled);
        m.put("questShellOnJoin", questShellOnJoin);
        m.put("mirrorVisible", mirrorVisible);
        m.put("mirrorScale", mirrorScale);
        m.put("openLinksIn", openLinksIn);
        m.put("insertOverlay", insertOverlay);
        m.put("overlayHeightFraction", overlayHeightFraction);
        m.put("overlayPosition", overlayPosition);
        m.put("showSkeleton", showSkeleton);
        m.put("showCameraFeed", showCameraFeed);
        m.put("showJoints", showJoints);
        m.put("showBones", showBones);
        m.put("tabletEnabled", tabletEnabled);
        m.put("tabletScale", tabletScale);
        m.put("tabletOpacity", tabletOpacity);
        m.put("tabletAnimSpeed", tabletAnimSpeed);
        m.put("tabletShowLeftArm", tabletShowLeftArm);
        m.put("tabletShowRightArm", tabletShowRightArm);
        m.put("hotbarArms", hotbarArms);
        m.put("grabEnabled", grabEnabled);
        m.put("grabReach", grabReach);
        m.put("grabSmoothing", grabSmoothing);
        m.put("throwPower", throwPower);
        m.put("maxThrowSpeed", maxThrowSpeed);
        m.put("allowGrabPlayers", allowGrabPlayers);
        m.put("allowGrabEntities", allowGrabEntities);
        m.put("allowGrabBlocks", allowGrabBlocks);
        m.put("gorillaEnabled", gorillaEnabled);
        m.put("pushStrength", pushStrength);
        m.put("jumpBoost", jumpBoost);
        m.put("friction", friction);
        m.put("climbFactor", climbFactor);
        m.put("maxSpeed", maxSpeed);
        m.put("backroomsEnabled", backroomsEnabled);
        m.put("backroomsSeed", backroomsSeed);
        m.put("chaserSpeed", chaserSpeed);
        m.put("chaserSightRange", chaserSightRange);
        m.put("chaserSightAngle", chaserSightAngle);
        m.put("horrorIntensity", horrorIntensity);
        m.put("horrorShake", horrorShake);
        m.put("horrorVignette", horrorVignette);
        m.put("horrorSound", horrorSound);

        Map<String, Object> t = new LinkedHashMap<>();
        t.put("transport", tracking.transport);
        t.put("wsUrl", tracking.wsUrl);
        t.put("udpPort", tracking.udpPort);
        t.put("bindAddress", tracking.bindAddress);
        t.put("minCutoff", tracking.minCutoff);
        t.put("beta", tracking.beta);
        t.put("smoothDamping", tracking.smoothDamping);
        t.put("staleAfterMs", tracking.staleAfterMs);
        t.put("leftHanded", tracking.leftHanded);
        m.put("tracking", t);

        Map<String, Object> md = new LinkedHashMap<>();
        md.put("maxPhotos", media.maxPhotos);
        md.put("photoMaxWidth", media.photoMaxWidth);
        md.put("wallpaperSlot", media.wallpaperSlot);
        m.put("media", md);

        Map<String, Object> b = new LinkedHashMap<>();
        b.put("corridorWidth", backrooms.corridorWidth);
        b.put("roomSizeMin", backrooms.roomSizeMin);
        b.put("roomSizeMax", backrooms.roomSizeMax);
        b.put("loopChancePercent", backrooms.loopChancePercent);
        b.put("lightLevel", backrooms.lightLevel);
        m.put("backrooms", b);
        return m;
    }

    public void save() {
        try {
            Files.createDirectories(configPath.getParent());
            Files.writeString(configPath, Json.write(toMap()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // config is convenience, never fatal
        }
    }

    // -------------------------------------------------------------- helpers
    private static String str(Map<String, Object> m, String k, String def) {
        Object v = m.get(k);
        return v == null ? def : String.valueOf(v);
    }

    private static boolean bool(Map<String, Object> m, String k, boolean def) {
        Object v = m.get(k);
        if (v instanceof Boolean b) return b;
        if (v instanceof String s) return Boolean.parseBoolean(s);
        return def;
    }

    private static double dbl(Map<String, Object> m, String k, double def) {
        Object v = m.get(k);
        return v instanceof Number n ? n.doubleValue() : def;
    }
}
