package com.win.cinematicswords.client;

import com.win.cinematicswords.network.CutscenePayload;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class CinematicClientState {
    private static final Random RANDOM = new Random();

    public static class ScreenSlash {
        public final float normX;
        public final float normY;
        public final float angleDeg;
        public final float lengthRatio;
        public final int argb;
        public int age;
        public int maxAge;
        public boolean keepFrozen;

        public ScreenSlash(float normX, float normY, float angleDeg, float lengthRatio, int argb, int maxAge, boolean keepFrozen) {
            this.normX = normX;
            this.normY = normY;
            this.angleDeg = angleDeg;
            this.lengthRatio = lengthRatio;
            this.argb = argb;
            this.age = 0;
            this.maxAge = maxAge;
            this.keepFrozen = keepFrozen;
        }
    }

    public static class CrystalShard {
        public float normX;
        public float normY;
        public float vx;
        public float vy;
        public float rot;
        public float vRot;
        public float size;
        public int argb;
        public int age;
        public int maxAge;

        public CrystalShard(float normX, float normY, float vx, float vy, float rot, float vRot, float size, int argb, int maxAge) {
            this.normX = normX;
            this.normY = normY;
            this.vx = vx;
            this.vy = vy;
            this.rot = rot;
            this.vRot = vRot;
            this.size = size;
            this.argb = argb;
            this.age = 0;
            this.maxAge = maxAge;
        }
    }

    private static boolean active = false;
    private static byte swordType = 0;
    private static int totalTicks = 200;
    private static int currentTick = 0;
    private static int phase = 1;
    private static int themeColor = 0xFFFFFFFF;

    private static float currentFov = 1.0F;
    private static float targetFov = 1.0F;
    private static float shakeIntensity = 0.0F;

    private static float flashAlpha = 0.0F;
    private static int flashColor = 0xFFFFFFFF;

    private static float letterboxProgress = 0.0F;
    private static boolean detonated = false;

    public static final List<ScreenSlash> SLASHES = new ArrayList<>();
    public static final List<CrystalShard> SHARDS = new ArrayList<>();

    public static void handlePacket(CutscenePayload payload) {
        switch (payload.action()) {
            case CutscenePayload.ACTION_START -> {
                active = true;
                swordType = payload.swordType();
                totalTicks = Math.max(1, payload.totalTicks());
                currentTick = 0;
                phase = 1;
                themeColor = payload.colorArgb();
                targetFov = payload.arg2() > 0.1F ? payload.arg2() : 0.78F;
                shakeIntensity = Math.max(shakeIntensity, payload.arg1() * 0.4F);
                flashAlpha = 0.35F;
                flashColor = payload.colorArgb();
                detonated = false;
                SLASHES.clear();
                SHARDS.clear();
            }
            case CutscenePayload.ACTION_PHASE -> {
                if (!active) return;
                phase = payload.phase();
                currentTick = payload.currentTick();
                targetFov = payload.arg2() > 0.1F ? payload.arg2() : 1.0F;
                shakeIntensity = Math.max(shakeIntensity, payload.arg1());
                if (swordType == CutscenePayload.SWORD_DIMENSIONAL && phase == 4 && !detonated) {
                    detonated = true;
                    // Burst all frozen rifts into crystal shards!
                    for (ScreenSlash s : SLASHES) {
                        s.keepFrozen = false;
                        s.age = 0;
                        s.maxAge = 18;
                    }
                    spawnCrystalShards(48, 0.5F, 0.5F, 0.055F);
                }
            }
            case CutscenePayload.ACTION_SLASH -> {
                if (!active) return;
                int count = Math.max(1, Math.round(payload.arg1()));
                boolean freezeRift = (swordType == CutscenePayload.SWORD_DIMENSIONAL);
                for (int i = 0; i < count; i++) {
                    float nx = 0.12F + RANDOM.nextFloat() * 0.76F;
                    float ny = 0.14F + RANDOM.nextFloat() * 0.72F;
                    float ang = (RANDOM.nextFloat() - 0.5F) * 165.0F;
                    float len = freezeRift ? (0.45F + RANDOM.nextFloat() * 0.95F) : (0.55F + RANDOM.nextFloat() * 0.75F);
                    SLASHES.add(new ScreenSlash(nx, ny, ang, len, payload.colorArgb(), freezeRift ? 220 : 14, freezeRift));
                    if (freezeRift) {
                        spawnCrystalShards(3, nx, ny, 0.025F);
                    }
                }
                shakeIntensity = Math.max(shakeIntensity, payload.arg2());
            }
            case CutscenePayload.ACTION_FLASH -> {
                if (!active) return;
                flashAlpha = Math.max(flashAlpha, Math.min(1.0F, payload.arg1()));
                flashColor = payload.colorArgb();
                shakeIntensity = Math.max(shakeIntensity, payload.arg2());
            }
            case CutscenePayload.ACTION_END -> reset();
            default -> {}
        }
    }

    private static void spawnCrystalShards(int count, float cx, float cy, float speed) {
        for (int i = 0; i < count; i++) {
            float ang = RANDOM.nextFloat() * (float) (Math.PI * 2.0);
            float spd = speed * (0.4F + RANDOM.nextFloat() * 1.1F);
            int col = switch (RANDOM.nextInt(3)) {
                case 0 -> 0xFF88F4FF;
                case 1 -> 0xFFE577FF;
                default -> 0xFFFFFFFF;
            };
            SHARDS.add(new CrystalShard(
                    cx, cy,
                    (float) Math.cos(ang) * spd,
                    (float) Math.sin(ang) * spd,
                    RANDOM.nextFloat() * 360.0F,
                    (RANDOM.nextFloat() - 0.5F) * 26.0F,
                    3.0F + RANDOM.nextFloat() * 6.5F,
                    col,
                    18 + RANDOM.nextInt(18)
            ));
        }
    }

    public static void tick(MinecraftClient client) {
        if (!active) return;
        if (client.player == null || client.world == null) {
            reset();
            return;
        }
        if (client.isPaused()) return;

        currentTick++;

        // Smooth FOV interpolation (snappier for Dimensional Shatterer light-speed snap!)
        float fovLerp = (swordType == CutscenePayload.SWORD_DIMENSIONAL) ? 0.24F : 0.14F;
        currentFov += (targetFov - currentFov) * fovLerp;

        // Smooth camera shake decay
        shakeIntensity *= 0.90F;
        if (shakeIntensity < 0.01F) shakeIntensity = 0.0F;

        // Flash fade
        flashAlpha *= 0.84F;
        if (flashAlpha < 0.01F) flashAlpha = 0.0F;

        // Letterbox bars slide in quickly, slide out cleanly in final 20 ticks
        float targetBar = (currentTick < totalTicks - 22) ? 1.0F : 0.0F;
        letterboxProgress += (targetBar - letterboxProgress) * 0.20F;

        // Update slashes
        Iterator<ScreenSlash> sit = SLASHES.iterator();
        while (sit.hasNext()) {
            ScreenSlash s = sit.next();
            if (!s.keepFrozen) {
                s.age++;
                if (s.age >= s.maxAge) sit.remove();
            } else if (s.age < 8) {
                s.age++;
            }
        }

        // Update shards
        Iterator<CrystalShard> cit = SHARDS.iterator();
        while (cit.hasNext()) {
            CrystalShard sh = cit.next();
            sh.age++;
            sh.normX += sh.vx;
            sh.normY += sh.vy;
            sh.rot += sh.vRot;
            sh.vx *= 0.94F;
            sh.vy *= 0.94F;
            if (sh.age >= sh.maxAge) cit.remove();
        }

        if (currentTick >= totalTicks + 12) {
            reset();
        }
    }

    public static void reset() {
        active = false;
        swordType = 0;
        currentTick = 0;
        totalTicks = 200;
        phase = 1;
        currentFov = 1.0F;
        targetFov = 1.0F;
        shakeIntensity = 0.0F;
        flashAlpha = 0.0F;
        letterboxProgress = 0.0F;
        detonated = false;
        SLASHES.clear();
        SHARDS.clear();
    }

    public static boolean isActive() {
        return active;
    }

    public static byte getSwordType() {
        return swordType;
    }

    public static int getCurrentTick() {
        return currentTick;
    }

    public static int getTotalTicks() {
        return totalTicks;
    }

    public static int getPhase() {
        return phase;
    }

    public static int getThemeColor() {
        return themeColor;
    }

    public static float getFovMultiplier() {
        if (!active) return 1.0F;
        return Math.max(0.45F, Math.min(1.60F, currentFov));
    }

    public static float getShakeIntensity() {
        return active ? shakeIntensity : 0.0F;
    }

    public static float getFlashAlpha() {
        return flashAlpha;
    }

    public static int getFlashColor() {
        return flashColor;
    }

    public static float getLetterboxProgress() {
        return letterboxProgress;
    }

    public static boolean isDetonated() {
        return detonated;
    }
}
