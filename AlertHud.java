package shore.alerts;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.ArrayDeque;
import java.util.function.Supplier;

public class AlertHud {
    private static final long[] DURATION = {0, 5000, 7000, 10000, 15000};
    private final ArrayDeque<Donation> queue = new ArrayDeque<>();
    private Donation current;
    private Supplier<PlayerSkinRenderCache.RenderInfo> skin;
    private long start;

    public void add(Donation d) { queue.add(d); }

    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (current != null && now - start > DURATION[current.tier()]) current = null;
        if (current == null) {
            current = queue.poll();
            if (current == null) return;
            start = now;
            skin = mc.playerSkinRenderCache().createLookup(ResolvableProfile.createUnresolved(current.name()));
            playSound(mc, current.tier());
        }
        long age = now - start;
        float t = age / 1000f;
        // 0..1: slides/zooms in at the start and out at the end
        float in = ease(Math.min(1f, age / 500f));
        float out = ease(Math.min(1f, (DURATION[current.tier()] - age) / 500f));
        float show = Math.max(0f, Math.min(in, out));
        switch (current.tier()) {
            case 1 -> basic(g, mc, show);
            case 2 -> big(g, mc, t, show);
            case 3 -> huge(g, mc, t, show);
            default -> god(g, mc, t, show);
        }
    }

    // 10M: black box sliding in from the right side
    private void basic(GuiGraphics g, Minecraft mc, float show) {
        int w = 170, h = 40;
        int x = g.guiWidth() - Math.round((w + 6) * show);
        int y = g.guiHeight() / 4;
        g.fill(x, y, x + w, y + h, 0xE0000000);
        g.fill(x, y, x + 2, y + h, 0xFF55FF55);
        face(g, x + 8, y + 6, 28);
        g.drawString(mc.font, current.name(), x + 43, y + 9, 0xFFFFFFFF, true);
        g.drawString(mc.font, "donated " + current.pretty(), x + 43, y + 23, 0xFF55FF55, true);
    }

    // 100M: gold card dropping in with confetti
    private void big(GuiGraphics g, Minecraft mc, float t, float show) {
        int cx = g.guiWidth() / 2;
        int y = Math.round(-90 + 120 * show);
        confetti(g, t, 70, show);
        int glow = 3 + Math.round(2 * (float) Math.sin(t * 6));
        g.fill(cx - 100 - glow, y - glow, cx + 100 + glow, y + 74 + glow, 0x66FFAA00);
        g.fill(cx - 100, y, cx + 100, y + 74, 0xF0000000);
        face(g, cx - 18, y + 6, 36);
        text(g, mc, current.name(), cx, y + 47, 1.2f, 0xFFFFFFFF);
        text(g, mc, "DONATED " + current.pretty() + "!", cx, y + 61, 1.2f, 0xFFFFD700);
    }

    // 1B: flash, spinning rays, fireworks, shaking face
    private void huge(GuiGraphics g, Minecraft mc, float t, float show) {
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        g.fill(0, 0, w, h, color(0x100020, 0.55f * show));
        rays(g, cx, cy, t * 0.8f, 16, 0xFFAA00, 0.35f * show);
        fireworks(g, t, show);
        confetti(g, t, 140, show);
        float shake = Math.max(0, 1.5f - t) * 6;
        int sx = cx + Math.round((float) Math.sin(t * 70) * shake);
        int sy = cy + Math.round((float) Math.cos(t * 55) * shake);
        int size = Math.max(1, Math.round(64 * show * (1 + 0.06f * (float) Math.sin(t * 8))));
        g.fill(sx - size / 2 - 4, sy - size / 2 - 4, sx + size / 2 + 4, sy + size / 2 + 4, 0xFFFFD700);
        face(g, sx - size / 2, sy - size / 2, size);
        text(g, mc, "1 BILLION CLUB", sx, sy - 70, 2.6f * show, rainbow(t));
        text(g, mc, current.name(), sx, sy + 46, 2f * show, 0xFFFFFFFF);
        text(g, mc, "DONATED " + current.pretty(), sx, sy + 68, 1.8f * show, 0xFFFFD700);
        g.fill(0, 0, w, h, color(0xFFFFFF, Math.max(0, 1 - t * 2)));
    }

    // 10B: God of Shore SMP
    private void god(GuiGraphics g, Minecraft mc, float t, float show) {
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2 + 6;
        g.fill(0, 0, w, h, color(0x000000, 0.8f * show));
        rays(g, cx, cy, t * 0.5f, 24, 0xFFD700, 0.30f * show);
        rays(g, cx, cy, -t * 0.9f, 12, rainbow(t) & 0xFFFFFF, 0.30f * show);
        for (int i = 0; i < 3; i++) {
            float p = (t * 0.7f + i / 3f) % 1f;
            ring(g, cx, cy, 30 + p * w / 2f, color(0xFFFFFF, (1 - p) * show));
        }
        fireworks(g, t, show);
        fireworks(g, t + 0.45f, show);
        confetti(g, t, 240, show);
        int size = Math.max(1, Math.round(64 * show));
        int fy = cy + Math.round((float) Math.sin(t * 2) * 4) - size / 2;
        ring(g, cx, fy - 8, 26, color(0xFFFF88, show)); // halo
        g.fill(cx - size / 2 - 5, fy - 5, cx + size / 2 + 5, fy + size + 5, rainbow(t * 2));
        face(g, cx - size / 2, fy, size);
        float pulse = 1 + 0.08f * (float) Math.sin(t * 7);
        float fit = Math.min(3.2f, (w - 20) / (float) mc.font.width("GOD OF SHORE SMP") / 1.1f);
        text(g, mc, "GOD OF SHORE SMP", cx, cy - 78, fit * pulse * show, rainbow(t * 1.5f));
        text(g, mc, current.name(), cx, cy + 50, 2.4f * show, 0xFFFFFFFF);
        text(g, mc, "DONATED " + current.pretty(), cx, cy + 76, 2f * show, 0xFFFFD700);
        float flash = Math.max(0, 1 - t * 1.5f);
        if (t > 2 && t < 2.4f) flash = (2.4f - t) * 2;
        g.fill(0, 0, w, h, color(0xFFFFFF, flash));
    }

    private void face(GuiGraphics g, int x, int y, int size) {
        PlayerFaceRenderer.draw(g, skin.get().playerSkin(), x, y, size);
    }

    private static void text(GuiGraphics g, Minecraft mc, String s, int x, int y, float scale, int color) {
        if (scale < 0.05f) return;
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(scale, scale);
        g.drawString(mc.font, s, -mc.font.width(s) / 2, -4, color, true);
        g.pose().popMatrix();
    }

    private static void rays(GuiGraphics g, int cx, int cy, float angle, int count, int rgb, float alpha) {
        int length = g.guiWidth();
        for (int i = 0; i < count; i++) {
            g.pose().pushMatrix();
            g.pose().translate((float) cx, (float) cy);
            g.pose().rotate(angle + (float) (i * Math.PI * 2 / count));
            for (int s = 1; s <= 8; s++) { // wider the further out
                g.fill((s - 1) * length / 8, -s * 2, s * length / 8, s * 2, color(rgb, alpha));
            }
            g.pose().popMatrix();
        }
    }

    private static void ring(GuiGraphics g, int cx, int cy, float radius, int color) {
        for (int i = 0; i < 90; i++) {
            double a = i * Math.PI * 2 / 90;
            int x = cx + (int) (Math.cos(a) * radius), y = cy + (int) (Math.sin(a) * radius);
            g.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    private static void confetti(GuiGraphics g, float t, int count, float show) {
        for (int i = 0; i < count; i++) {
            int x = (int) (rand(i) * g.guiWidth() + Math.sin(t * 3 + i) * 8);
            int y = (int) ((rand(i + 999) + t * (0.2f + rand(i + 500) * 0.4f)) % 1f * g.guiHeight());
            g.fill(x, y, x + 3, y + 5, color(rainbow(rand(i + 77) * 3) & 0xFFFFFF, show));
        }
    }

    private static void fireworks(GuiGraphics g, float t, float show) {
        for (int f = 0; f < 4; f++) {
            float time = t * 0.9f + f * 0.27f;
            int burst = (int) time * 4 + f;
            float p = time % 1f;
            int cx = (int) ((0.1f + rand(burst) * 0.8f) * g.guiWidth());
            int cy = (int) ((0.1f + rand(burst + 31) * 0.6f) * g.guiHeight());
            int rgb = rainbow(rand(burst + 7) * 3) & 0xFFFFFF;
            for (int i = 0; i < 28; i++) {
                double a = i * Math.PI * 2 / 28;
                float r = ease(p) * (40 + (i % 2) * 18);
                int x = cx + (int) (Math.cos(a) * r), y = cy + (int) (Math.sin(a) * r + p * p * 25);
                g.fill(x, y, x + 3, y + 3, color(rgb, (1 - p) * show));
            }
        }
    }

    private static void playSound(Minecraft mc, int tier) {
        if (mc.player == null) return;
        SoundEvent sound = switch (tier) {
            case 1 -> SoundEvents.PLAYER_LEVELUP;
            case 2 -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
            case 3 -> SoundEvents.TOTEM_USE;
            default -> SoundEvents.ENDER_DRAGON_DEATH;
        };
        mc.player.playSound(sound, 1f, 1f);
        if (tier == 4) mc.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
    }

    private static float ease(float x) { float i = 1 - Math.max(0, Math.min(1, x)); return 1 - i * i * i; }

    private static float rand(int seed) {
        double v = Math.sin(seed * 12.9898) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static int color(int rgb, float alpha) {
        return (Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24) | rgb;
    }

    private static int rainbow(float t) {
        return 0xFF000000 | (java.awt.Color.HSBtoRGB(t * 0.35f, 0.75f, 1f) & 0xFFFFFF);
    }
}
