package com.win.cinematicswords.client;

import com.win.cinematicswords.network.CutscenePayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;

public class CinematicHudRenderer {
    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!CinematicClientState.isActive()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        int tick = CinematicClientState.getCurrentTick();
        int total = Math.max(1, CinematicClientState.getTotalTicks());
        byte sword = CinematicClientState.getSwordType();
        int phase = CinematicClientState.getPhase();
        float lb = CinematicClientState.getLetterboxProgress();

        // 1. Atmospheric color tint & cinematic vignette
        int tintBase = switch (sword) {
            case CutscenePayload.SWORD_CELESTIAL -> 0x001E4466;
            case CutscenePayload.SWORD_CRIMSON -> 0x0048040C;
            case CutscenePayload.SWORD_AETHER -> 0x001A2C55;
            case CutscenePayload.SWORD_DIMENSIONAL -> 0x001B0630;
            default -> 0x00000000;
        };
        float tintStrength = (sword == CutscenePayload.SWORD_DIMENSIONAL || sword == CutscenePayload.SWORD_CRIMSON) ? 0.56F : 0.34F;
        if (sword == CutscenePayload.SWORD_DIMENSIONAL && phase == 3) tintStrength = 0.72F;
        int tintAlpha = clampAlpha(tintStrength * lb);
        if (tintAlpha > 4) {
            context.fill(0, 0, w, h, (tintAlpha << 24) | tintBase);
        }

        // Dark outer edge vignette
        int vigAlpha = clampAlpha(0.55F * lb);
        if (vigAlpha > 4) {
            int vigColor = (vigAlpha << 24);
            context.fillGradient(0, 0, w, h / 4, vigColor, 0x00000000);
            context.fillGradient(0, h - h / 4, w, h, 0x00000000, vigColor);
        }

        // 2. Sword-specific centerpiece HUD artistry
        if (sword == CutscenePayload.SWORD_CRIMSON && phase >= 2 && phase <= 3) {
            drawBloodMoonRing(context, w / 2.0F, h * 0.28F, Math.min(w, h) * 0.16F, tick);
        } else if (sword == CutscenePayload.SWORD_AETHER && phase >= 2 && phase <= 3) {
            drawHudLightningEdges(context, w, h, tick);
        }

        // 3. Dimensional rift slashes & sword slash streaks
        MatrixStack matrices = context.getMatrices();
        for (CinematicClientState.ScreenSlash s : CinematicClientState.SLASHES) {
            float life = s.keepFrozen
                    ? (CinematicClientState.getPhase() == 3 ? (0.85F + 0.15F * (float) Math.sin(tick * 0.55F)) : 0.95F)
                    : (1.0F - (s.age / (float) Math.max(1, s.maxAge)));
            if (life <= 0.04F) continue;

            float cx = s.normX * w;
            float cy = s.normY * h;
            int halfLen = (int) (Math.max(w, h) * s.lengthRatio * 0.5F);
            int outerThick = s.keepFrozen ? (phase == 4 ? 7 : 4) : 6;
            int coreThick = s.keepFrozen ? (phase == 4 ? 3 : 1) : 2;

            int glowA = clampAlpha(0.72F * life);
            int coreA = clampAlpha(0.98F * life);
            int outerColor = (glowA << 24) | (s.argb & 0x00FFFFFF);
            int coreColor = (coreA << 24) | 0x00FFFFFF;

            matrices.push();
            matrices.translate(cx, cy, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(s.angleDeg));
            context.fill(-halfLen, -outerThick, halfLen, outerThick, outerColor);
            context.fill(-halfLen, -coreThick, halfLen, coreThick, coreColor);
            matrices.pop();
        }

        // 4. Flying crystal shards (Dimensional Shatterer!)
        for (CinematicClientState.CrystalShard sh : CinematicClientState.SHARDS) {
            float life = 1.0F - (sh.age / (float) Math.max(1, sh.maxAge));
            int a = clampAlpha(life);
            if (a < 8) continue;
            int r = Math.max(1, Math.round(sh.size * life));
            matrices.push();
            matrices.translate(sh.normX * w, sh.normY * h, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(sh.rot));
            context.fill(-r, -r, r, r, (a << 24) | (sh.argb & 0x00FFFFFF));
            context.fill(-Math.max(1, r / 2), -Math.max(1, r / 2), Math.max(1, r / 2), Math.max(1, r / 2), (a << 24) | 0x00FFFFFF);
            matrices.pop();
        }

        // 5. Cinema Letterbox Bars (11% top & bottom)
        int barHeight = Math.round(h * 0.115F * lb);
        if (barHeight > 0) {
            context.fill(0, 0, w, barHeight, 0xFF06040A);
            context.fill(0, h - barHeight, w, h, 0xFF06040A);
            // Sleek glowing accent hairline on bars
            int accent = (clampAlpha(0.75F * lb) << 24) | (CinematicClientState.getThemeColor() & 0x00FFFFFF);
            context.fill(0, barHeight, w, barHeight + 1, accent);
            context.fill(0, h - barHeight - 1, w, h - barHeight, accent);
        }

        // 6. Anime Skill Title Banner (dramatic fade-in during first 2.5s)
        TextRenderer tr = client.textRenderer;
        if (tick < 62) {
            float alphaF = tick < 8 ? (tick / 8.0F) : (tick > 44 ? (62 - tick) / 18.0F : 1.0F);
            int ta = clampAlpha(alphaF);
            if (ta >= 10) {
                Text title = Text.translatable("cutscene.cinematicswords.title." + sword);
                Text sub = Text.translatable("cutscene.cinematicswords.sub." + sword);
                float scale = (tick < 6) ? (1.85F - (tick / 6.0F) * 0.45F) : 1.40F;

                matrices.push();
                matrices.translate(w / 2.0F, h * 0.22F, 0.0F);
                matrices.scale(scale, scale, 1.0F);
                int tColor = (ta << 24) | (CinematicClientState.getThemeColor() & 0x00FFFFFF);
                context.drawCenteredTextWithShadow(tr, title, 0, -4, tColor);
                matrices.pop();

                context.drawCenteredTextWithShadow(tr, sub, w / 2, Math.round(h * 0.22F) + 14, (ta << 24) | 0x00FFFFFF);
            }
        }

        // 7. Phase subtitle & glowing progress timeline inside bottom letterbox bar
        if (barHeight >= 16) {
            int subAlpha = clampAlpha(0.92F * lb);
            if (subAlpha >= 10) {
                Text phaseText = Text.translatable("cutscene.cinematicswords.phase." + sword + "." + phase);
                int baseY = h - barHeight + Math.max(4, (barHeight - 18) / 2);
                context.drawCenteredTextWithShadow(tr, phaseText, w / 2, baseY, (subAlpha << 24) | 0x00FFFFFF);

                int barW = Math.round(w * 0.42F);
                int barX = (w - barW) / 2;
                int barY = baseY + 12;
                float prog = Math.min(1.0F, tick / (float) total);
                context.fill(barX, barY, barX + barW, barY + 2, 0x66FFFFFF);
                int progCol = (subAlpha << 24) | (CinematicClientState.getThemeColor() & 0x00FFFFFF);
                context.fill(barX, barY, barX + Math.round(barW * prog), barY + 2, progCol);
            }
        }

        // 8. Full-screen impact flash overlay (on top of everything!)
        float flash = CinematicClientState.getFlashAlpha();
        if (flash > 0.02F) {
            int fa = clampAlpha(flash);
            context.fill(0, 0, w, h, (fa << 24) | (CinematicClientState.getFlashColor() & 0x00FFFFFF));
        }
    }

    private static void drawBloodMoonRing(DrawContext context, float cx, float cy, float radius, int tick) {
        MatrixStack matrices = context.getMatrices();
        int segs = 28;
        for (int i = 0; i < segs; i++) {
            float ang = (i / (float) segs) * (float) (Math.PI * 2.0) + tick * 0.03F;
            float sx = cx + (float) Math.cos(ang) * radius;
            float sy = cy + (float) Math.sin(ang) * radius;
            matrices.push();
            matrices.translate(sx, sy, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.toDegrees(ang) + 90.0F));
            context.fill(-7, -3, 7, 3, 0x99CC0018);
            context.fill(-6, -1, 6, 1, 0xDDFF3344);
            matrices.pop();
        }
    }

    private static void drawHudLightningEdges(DrawContext context, int w, int h, int tick) {
        if ((tick / 2) % 3 != 0) return;
        int boltCol = 0xAA88EEFF;
        int coreCol = 0xEEFFFFFF;
        for (int side = 0; side < 2; side++) {
            int baseX = (side == 0) ? (int) (w * 0.08F) : (int) (w * 0.92F);
            int curX = baseX;
            int curY = (int) (h * 0.12F);
            for (int seg = 0; seg < 6; seg++) {
                int jitter = (((tick * 17 + seg * 31 + side * 13) % 21) - 10) * 2;
                int nextX = baseX + jitter;
                int nextY = curY + (int) (h * 0.12F);
                context.fill(Math.min(curX, nextX) - 2, curY, Math.max(curX, nextX) + 2, nextY, boltCol);
                context.fill(Math.min(curX, nextX), curY, Math.max(curX, nextX) + 1, nextY, coreCol);
                curX = nextX;
                curY = nextY;
            }
        }
    }

    private static int clampAlpha(float alpha01) {
        return Math.max(0, Math.min(255, Math.round(alpha01 * 255.0F)));
    }
}
