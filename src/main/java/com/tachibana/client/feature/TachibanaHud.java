package com.tachibana.client.feature;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Lightweight client-only HUD. Reflection keeps Minecraft classes out of the
 * compile classpath; the game itself is supplied by the user's 1.12.2 install.
 */
public final class TachibanaHud {
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<Long>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<Long>();
    private static boolean lastLeft;
    private static boolean lastRight;
    private static boolean lastMenuKey;
    private static boolean menuOpen;
    private static boolean hudEnabled = true;
    private static boolean keysEnabled = true;
    private static boolean armorEnabled = true;
    private static boolean coordsEnabled = true;
    private static boolean crosshairEnabled = true;
    private static int crosshairSize = 5;
    private static int crosshairGap = 3;
    private static long lastToggle;

    private TachibanaHud() { }

    public static boolean isCustomCrosshairEnabled() { return crosshairEnabled; }

    public static boolean isZoomHeld() { return keyDown(46); } // C

    public static void render() {
        try {
            pollClicks();
            pollMenu();
            Object minecraft = minecraft();
            if (minecraft == null) return;
            Object font = field(minecraft, "fontRenderer");
            if (font == null) return;
            int y = 5;

            if (hudEnabled) {
                draw(font, "§bTACHIBANA §7| §f1.12.2", 5, y, 0xFFFFFF); y += 11;
                draw(font, "§fFPS: §a" + invokeStaticInt("net.minecraft.client.Minecraft", "getDebugFPS"), 5, y, 0xFFFFFF); y += 11;
                draw(font, "§fCPS: §e" + cps(LEFT_CLICKS) + " §7/ §e" + cps(RIGHT_CLICKS), 5, y, 0xFFFFFF); y += 11;
                if (coordsEnabled) {
                    Object player = field(minecraft, "player");
                    if (player != null) {
                        draw(font, String.format("§fXYZ: §a%.1f §7/ §a%.1f §7/ §a%.1f",
                                number(player, "posX"), number(player, "posY"), number(player, "posZ")),
                                5, y, 0xFFFFFF);
                    }
                }
            }

            if (keysEnabled) drawKeys(font);
            if (armorEnabled) drawArmor(font, minecraft);
            if (menuOpen) drawMenu(font);
        } catch (Throwable ignored) {
            // A HUD rendering failure must not crash the Minecraft render loop.
        }
    }

    private static void pollClicks() {
        boolean left = mouseDown(0), right = mouseDown(1);
        long now = System.currentTimeMillis();
        if (left && !lastLeft) LEFT_CLICKS.addLast(now);
        if (right && !lastRight) RIGHT_CLICKS.addLast(now);
        lastLeft = left; lastRight = right;
        trim(LEFT_CLICKS, now); trim(RIGHT_CLICKS, now);
    }

    private static void trim(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) clicks.removeFirst();
    }

    private static int cps(Deque<Long> clicks) { return clicks.size(); }

    private static void pollMenu() {
        boolean down = keyDown(66); // F8 opens/closes the module panel
        if (down && !lastMenuKey) menuOpen = !menuOpen;
        lastMenuKey = down;
        if (!menuOpen) return;
        long now = System.currentTimeMillis();
        if (now - lastToggle < 180L) return;
        if (keyDown(64)) { hudEnabled = !hudEnabled; lastToggle = now; }       // F6
        else if (keyDown(65)) { keysEnabled = !keysEnabled; lastToggle = now; } // F7
        else if (keyDown(67)) { armorEnabled = !armorEnabled; lastToggle = now; } // F9
        else if (keyDown(68)) { coordsEnabled = !coordsEnabled; lastToggle = now; } // F10
        else if (keyDown(87)) { crosshairEnabled = !crosshairEnabled; lastToggle = now; } // F11
    }

    private static void drawKeys(Object font) {
        int x = 8, y = 38;
        draw(font, "§f[ §bW §f]", x + 17, y, 0xFFFFFF);
        draw(font, "§bA §fS §bD", x, y + 10, 0xFFFFFF);
        draw(font, "§7SPACE", x + 5, y + 21, 0xFFFFFF);
        draw(font, "§7SHIFT", x + 5, y + 32, 0xFFFFFF);
        draw(font, "§fLMB §7" + cps(LEFT_CLICKS) + "  §fRMB §7" + cps(RIGHT_CLICKS),
                x, y + 43, 0xFFFFFF);
    }

    private static void drawArmor(Object font, Object minecraft) {
        Object player = field(minecraft, "player");
        Object inventory = field(player, "inventory");
        Object armor = field(inventory, "armorInventory");
        if (!(armor instanceof Iterable)) return;
        int count = 0;
        for (Object stack : (Iterable<?>) armor) {
            if (stack != null && !isEmpty(stack)) count++;
        }
        draw(font, "§fARMOR: §b" + count + "/4", 5, 78, 0xFFFFFF);
    }

    private static boolean isEmpty(Object stack) {
        try {
            Object result = call(stack, "isEmpty");
            return Boolean.TRUE.equals(result);
        } catch (Throwable ignored) { return false; }
    }

    private static void drawMenu(Object font) {
        draw(font, "§b§lTACHIBANA MODULES §7(RSHIFT cerrar)", 5, 105, 0xFFFFFF);
        draw(font, "§fF1 §7HUD: " + on(hudEnabled) + "   §fF2 §7Keystrokes: " + on(keysEnabled), 5, 117, 0xFFFFFF);
        draw(font, "§fF3 §7Armor: " + on(armorEnabled) + "   §fF4 §7Coords: " + on(coordsEnabled), 5, 129, 0xFFFFFF);
        draw(font, "§fF5 §7Crosshair: " + on(crosshairEnabled) + "   §fC §7Zoom (mantener)", 5, 141, 0xFFFFFF);
        draw(font, "§7Crosshair size " + crosshairSize + " / gap " + crosshairGap, 5, 153, 0xFFFFFF);
    }

    private static String keyLabel(String label, int code) {
        return (keyDown(code) ? "§a[" + label + "]" : "§7[" + label + "]");
    }

    private static String on(boolean value) { return value ? "§aON" : "§cOFF"; }

    public static void renderCrosshair() {
        try {
            Class<?> gl = Class.forName("org.lwjgl.opengl.GL11");
            gl.getMethod("glDisable", int.class).invoke(null, 3042);
            gl.getMethod("glLineWidth", float.class).invoke(null, 2.0F);
            gl.getMethod("glColor4f", float.class, float.class, float.class, float.class)
                    .invoke(null, 1.0F, 1.0F, 1.0F, 0.95F);
            gl.getMethod("glBegin", int.class).invoke(null, 1);
            float g = crosshairGap, s = crosshairSize;
            vertex(gl, -s-g, 0); vertex(gl, -g, 0);
            vertex(gl, s+g, 0); vertex(gl, g, 0);
            vertex(gl, 0, -s-g); vertex(gl, 0, -g);
            vertex(gl, 0, s+g); vertex(gl, 0, g);
            gl.getMethod("glEnd").invoke(null);
        } catch (Throwable ignored) { }
    }

    private static void vertex(Class<?> gl, float x, float y) throws Exception {
        gl.getMethod("glVertex2f", float.class, float.class).invoke(null, x, y);
    }

    private static void draw(Object font, String text, int x, int y, int color) {
        try {
            Method method = font.getClass().getMethod("drawStringWithShadow",
                    String.class, float.class, float.class, int.class);
            method.invoke(font, text, (float)x, (float)y, color);
        } catch (Throwable ignored) { }
    }

    private static Object minecraft() throws Exception {
        Class<?> c = Class.forName("net.minecraft.client.Minecraft");
        return c.getMethod("getMinecraft").invoke(null);
    }

    private static int invokeStaticInt(String className, String method) {
        try { return ((Number)Class.forName(className).getMethod(method).invoke(null)).intValue(); }
        catch (Throwable ignored) { return 0; }
    }

    private static Object field(Object target, String name) {
        if (target == null) return null;
        try {
            Field f = target.getClass().getField(name);
            return f.get(target);
        } catch (Throwable ignored) {
            try {
                Field f = target.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(target);
            } catch (Throwable ignoredAgain) { return null; }
        }
    }

    private static double number(Object target, String name) {
        Object value = field(target, name);
        return value instanceof Number ? ((Number)value).doubleValue() : 0.0;
    }

    private static Object call(Object target, String method) throws Exception {
        return target.getClass().getMethod(method).invoke(target);
    }

    private static boolean keyDown(int key) {
        try { return (Boolean)Class.forName("org.lwjgl.input.Keyboard").getMethod("isKeyDown", int.class).invoke(null, key); }
        catch (Throwable ignored) { return false; }
    }

    private static boolean mouseDown(int button) {
        try { return (Boolean)Class.forName("org.lwjgl.input.Mouse").getMethod("isButtonDown", int.class).invoke(null, button); }
        catch (Throwable ignored) { return false; }
    }
}
