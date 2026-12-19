package com.win.cinematicswords.server;

import com.win.cinematicswords.network.CutscenePayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class CutsceneManager {
    private static final DustParticleEffect CELESTIAL_CYAN = new DustParticleEffect(new Vector3f(0.45F, 0.92F, 1.0F), 1.6F);
    private static final DustParticleEffect CELESTIAL_WHITE = new DustParticleEffect(new Vector3f(1.0F, 0.98F, 0.85F), 1.5F);
    private static final DustParticleEffect CRIMSON_RED = new DustParticleEffect(new Vector3f(0.95F, 0.08F, 0.14F), 2.0F);
    private static final DustParticleEffect CRIMSON_DARK = new DustParticleEffect(new Vector3f(0.28F, 0.02F, 0.06F), 2.2F);
    private static final DustParticleEffect AETHER_GOLD = new DustParticleEffect(new Vector3f(1.0F, 0.86F, 0.25F), 1.7F);
    private static final DustParticleEffect AETHER_CYAN = new DustParticleEffect(new Vector3f(0.30F, 0.90F, 1.0F), 1.7F);
    private static final DustParticleEffect DIM_PURPLE = new DustParticleEffect(new Vector3f(0.68F, 0.22F, 1.0F), 1.6F);
    private static final DustParticleEffect DIM_MAGENTA = new DustParticleEffect(new Vector3f(0.96F, 0.34F, 1.0F), 1.5F);
    private static final DustParticleEffect DIM_CYAN = new DustParticleEffect(new Vector3f(0.40F, 0.92F, 1.0F), 1.5F);
    private static final DustParticleEffect DIM_WHITE = new DustParticleEffect(new Vector3f(1.0F, 0.95F, 1.0F), 1.3F);

    private static final Map<UUID, ActiveCutscene> ACTIVE = new HashMap<>();
    private static final Random RANDOM = new Random();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(CutsceneManager::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(CutsceneManager::clearAll);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> cancelForPlayer(handler.player.getUuid(), server));
    }

    public static boolean isInCutscene(UUID playerUuid) {
        return ACTIVE.containsKey(playerUuid);
    }

    public static void startCutscene(ServerPlayerEntity player, byte swordType) {
        int totalTicks = switch (swordType) {
            case CutscenePayload.SWORD_CELESTIAL -> 200;   // 10s
            case CutscenePayload.SWORD_CRIMSON -> 220;     // 11s
            case CutscenePayload.SWORD_AETHER -> 200;      // 10s
            case CutscenePayload.SWORD_DIMENSIONAL -> 240; // 12s
            default -> 200;
        };

        Vec3d look = player.getRotationVector();
        Vec3d horiz = new Vec3d(look.x, 0, look.z);
        if (horiz.lengthSquared() < 0.001) horiz = new Vec3d(0, 0, 1);
        horiz = horiz.normalize();

        Vec3d anchor = player.getPos().add(horiz.multiply(5.5));
        if (swordType == CutscenePayload.SWORD_DIMENSIONAL || swordType == CutscenePayload.SWORD_AETHER) {
            anchor = player.getPos().add(horiz.multiply(4.0));
        }

        ActiveCutscene cs = new ActiveCutscene(
                player.getUuid(),
                player.getServerWorld().getRegistryKey(),
                swordType,
                totalTicks,
                anchor,
                horiz,
                player.hasNoGravity()
        );
        ACTIVE.put(player.getUuid(), cs);

        // Protect caster cleanly during the cutscene without modifying permanent abilities
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, totalTicks + 30, 4, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, totalTicks + 30, 0, false, false));
        player.fallDistance = 0.0F;

        // Notify client to start cutscene HUD & letterbox
        ServerPlayNetworking.send(player, new CutscenePayload(
                CutscenePayload.ACTION_START, swordType, totalTicks, 0, 1, 1.0F, 0.78F, getSwordThemeColor(swordType)
        ));
    }

    private static int getSwordThemeColor(byte swordType) {
        return switch (swordType) {
            case CutscenePayload.SWORD_CELESTIAL -> 0xFF66EEFF;
            case CutscenePayload.SWORD_CRIMSON -> 0xFFFF2233;
            case CutscenePayload.SWORD_AETHER -> 0xFFFFDF44;
            case CutscenePayload.SWORD_DIMENSIONAL -> 0xFFCC66FF;
            default -> 0xFFFFFFFF;
        };
    }

    private static void cancelForPlayer(UUID playerUuid, MinecraftServer server) {
        ActiveCutscene cs = ACTIVE.remove(playerUuid);
        if (cs != null) {
            restorePlayerAndMobs(cs, server, false);
        }
    }

    private static void clearAll(MinecraftServer server) {
        for (ActiveCutscene cs : ACTIVE.values()) {
            restorePlayerAndMobs(cs, server, false);
        }
        ACTIVE.clear();
    }

    private static void restorePlayerAndMobs(ActiveCutscene cs, MinecraftServer server, boolean notifyClient) {
        ServerWorld world = server.getWorld(cs.worldKey);
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(cs.playerUuid);
        if (player != null) {
            player.setNoGravity(cs.casterHadNoGravity);
            player.fallDistance = 0.0F;
            if (notifyClient) {
                ServerPlayNetworking.send(player, new CutscenePayload(
                        CutscenePayload.ACTION_END, cs.swordType, cs.totalTicks, cs.tick, 4, 0.0F, 1.0F, 0
                ));
            }
        }
        if (world != null) {
            for (UUID id : cs.frozenMobs) {
                if (world.getEntity(id) instanceof LivingEntity living && living.isAlive()) {
                    living.setNoGravity(false);
                }
            }
        }
    }

    private static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;

        Iterator<Map.Entry<UUID, ActiveCutscene>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            ActiveCutscene cs = it.next().getValue();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(cs.playerUuid);
            ServerWorld world = server.getWorld(cs.worldKey);

            if (player == null || world == null || !player.isAlive() || player.getServerWorld().getRegistryKey() != cs.worldKey) {
                restorePlayerAndMobs(cs, server, false);
                it.remove();
                continue;
            }

            player.fallDistance = 0.0F;
            cs.tick++;

            // Keep enemies inside the arena frozen during phases 1-3
            double freezeRadius = cs.swordType == CutscenePayload.SWORD_DIMENSIONAL ? 22.0 : 18.0;
            if (cs.tick < cs.totalTicks - 25) {
                freezeEnemies(world, player, cs, freezeRadius);
            }

            switch (cs.swordType) {
                case CutscenePayload.SWORD_CELESTIAL -> tickCelestial(world, player, cs);
                case CutscenePayload.SWORD_CRIMSON -> tickCrimson(world, player, cs);
                case CutscenePayload.SWORD_AETHER -> tickAether(world, player, cs);
                case CutscenePayload.SWORD_DIMENSIONAL -> tickDimensional(world, player, cs);
                default -> {}
            }

            if (cs.tick >= cs.totalTicks) {
                restorePlayerAndMobs(cs, server, true);
                it.remove();
            }
        }
    }

    private static boolean isValidTarget(LivingEntity entity, ServerPlayerEntity caster) {
        if (entity == caster || !entity.isAlive() || entity.isSpectator()) return false;
        if (entity instanceof PlayerEntity) return false;
        if (entity instanceof ArmorStandEntity) return false;
        if (entity instanceof VillagerEntity) return false;
        if (entity instanceof TameableEntity tame && tame.isTamed()) return false;
        return true;
    }

    private static List<LivingEntity> getTargets(ServerWorld world, ServerPlayerEntity caster, Vec3d center, double radius) {
        Box box = new Box(
                center.x - radius, center.y - radius * 0.65, center.z - radius,
                center.x + radius, center.y + radius * 0.85, center.z + radius
        );
        return world.getEntitiesByClass(LivingEntity.class, box, e -> isValidTarget(e, caster));
    }

    private static void freezeEnemies(ServerWorld world, ServerPlayerEntity caster, ActiveCutscene cs, double radius) {
        List<LivingEntity> targets = getTargets(world, caster, cs.anchor, radius);
        for (LivingEntity e : targets) {
            e.setVelocity(Vec3d.ZERO);
            e.velocityModified = true;
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 25, 255, false, false));
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 25, 255, false, false));
            cs.frozenMobs.add(e.getUuid());
        }
    }

    private static void sendPhase(ServerPlayerEntity player, ActiveCutscene cs, int phase, float shake, float fovMult) {
        cs.phase = phase;
        ServerPlayNetworking.send(player, new CutscenePayload(
                CutscenePayload.ACTION_PHASE, cs.swordType, cs.totalTicks, cs.tick, phase, shake, fovMult, getSwordThemeColor(cs.swordType)
        ));
    }

    private static void sendFlash(ServerPlayerEntity player, ActiveCutscene cs, float alpha, float shake, int argb) {
        ServerPlayNetworking.send(player, new CutscenePayload(
                CutscenePayload.ACTION_FLASH, cs.swordType, cs.totalTicks, cs.tick, cs.phase, alpha, shake, argb
        ));
    }

    private static void sendSlash(ServerPlayerEntity player, ActiveCutscene cs, float count, float shake, int argb) {
        ServerPlayNetworking.send(player, new CutscenePayload(
                CutscenePayload.ACTION_SLASH, cs.swordType, cs.totalTicks, cs.tick, cs.phase, count, shake, argb
        ));
    }

    // -------------------------------------------------------------------------
    // 1. CELESTIAL CLEAVE (200 ticks = 10s)
    // -------------------------------------------------------------------------
    private static void tickCelestial(ServerWorld world, ServerPlayerEntity player, ActiveCutscene cs) {
        int t = cs.tick;
        Vec3d p = player.getPos();

        if (t == 1) {
            sendPhase(player, cs, 1, 0.15F, 0.72F);
            world.playSound(null, p.x, p.y, p.z, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 1.4F, 1.25F);
        } else if (t == 60) {
            sendPhase(player, cs, 2, 0.35F, 0.68F);
            sendFlash(player, cs, 0.45F, 0.45F, 0xCCEEFFFF);
            world.playSound(null, p.x, p.y, p.z, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.8F, 1.6F);
            world.playSound(null, p.x, p.y, p.z, SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.9F, 1.8F);
        } else if (t == 120) {
            sendPhase(player, cs, 3, 0.85F, 1.18F);
        } else if (t == 180) {
            sendPhase(player, cs, 4, 1.25F, 1.28F);
            sendFlash(player, cs, 0.92F, 1.4F, 0xFFFFFFFF);
            spawnRing(world, cs.anchor.add(0, 1.2, 0), 8.0, 64, ParticleTypes.END_ROD);
            spawnRing(world, cs.anchor.add(0, 1.5, 0), 11.0, 72, CELESTIAL_CYAN);
            spawnRing(world, cs.anchor.add(0, 1.0, 0), 5.0, 48, CELESTIAL_WHITE);
            world.spawnParticles(ParticleTypes.FLASH, cs.anchor.x, cs.anchor.y + 1.5, cs.anchor.z, 3, 0.5, 0.5, 0.5, 0);
            world.playSound(null, cs.anchor.x, cs.anchor.y, cs.anchor.z, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.8F, 1.35F);
            world.playSound(null, cs.anchor.x, cs.anchor.y, cs.anchor.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.4F, 1.2F);
            for (LivingEntity target : getTargets(world, player, cs.anchor, 15.0)) {
                target.timeUntilRegen = 0;
                target.damage(world.getDamageSources().playerAttack(player), 48.0F);
                Vec3d knock = target.getPos().subtract(cs.anchor).normalize().multiply(1.4).add(0, 0.65, 0);
                target.setVelocity(knock);
                target.velocityModified = true;
            }
        }

        // Phase 1 & 2 aura spirals
        if (t < 120 && t % 2 == 0) {
            double r = (t < 60) ? 2.8 : 4.2 + Math.sin(t * 0.2) * 0.6;
            for (int k = 0; k < 4; k++) {
                double ang = t * 0.28 + k * (Math.PI / 2.0);
                double px = p.x + Math.cos(ang) * r;
                double pz = p.z + Math.sin(ang) * r;
                double py = p.y + 0.4 + ((t % 40) / 40.0) * 2.8;
                world.spawnParticles(k % 2 == 0 ? CELESTIAL_CYAN : ParticleTypes.END_ROD, px, py, pz, 2, 0.08, 0.08, 0.08, 0.01);
            }
            if (t >= 60 && t % 12 == 0) {
                spawnRing(world, p.add(0, 3.0, 0), 3.6, 28, CELESTIAL_WHITE);
            }
        }

        // Phase 3: 3 giant dash-slashes at t = 120, 140, 160
        if (t == 120 || t == 140 || t == 160) {
            int idx = (t - 120) / 20;
            Vec3d dashDir = cs.forward.rotateY((float) ((idx - 1) * 0.35));
            player.setVelocity(dashDir.multiply(1.9).add(0, 0.15, 0));
            player.velocityModified = true;

            Vec3d waveCenter = p.add(dashDir.multiply(3.5)).add(0, 1.2, 0);
            spawnCrescentWave(world, waveCenter, dashDir, 5.5, (idx == 1 ? 0.45 : -0.35), CELESTIAL_CYAN, ParticleTypes.END_ROD);
            sendSlash(player, cs, 2.0F, 0.9F, 0xFF88F5FF);
            sendFlash(player, cs, 0.48F, 0.85F, 0xFFE6FCFF);
            world.playSound(null, waveCenter.x, waveCenter.y, waveCenter.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 2.0F, 0.7F + idx * 0.35F);
            world.playSound(null, waveCenter.x, waveCenter.y, waveCenter.z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.6F, 1.2F);

            for (LivingEntity target : getTargets(world, player, cs.anchor, 15.0)) {
                target.timeUntilRegen = 0;
                target.damage(world.getDamageSources().playerAttack(player), 28.0F);
                world.spawnParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getBodyY(0.5), target.getZ(), 2, 0.4, 0.4, 0.4, 0);
                world.spawnParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getBodyY(0.5), target.getZ(), 10, 0.35, 0.45, 0.35, 0.15);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 2. CRIMSON ECLIPSE (220 ticks = 11s)
    // -------------------------------------------------------------------------
    private static void tickCrimson(ServerWorld world, ServerPlayerEntity player, ActiveCutscene cs) {
        int t = cs.tick;
        Vec3d c = cs.anchor;

        if (t == 1) {
            sendPhase(player, cs, 1, 0.25F, 0.84F);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 1.1F, 0.65F);
        }
        if (t == 10 || t == 30 || t == 50) {
            sendFlash(player, cs, 0.22F, 0.55F, 0xCC990018);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.PLAYERS, 2.0F, 0.85F + (t / 150.0F));
        }

        if (t == 60) {
            sendPhase(player, cs, 2, 0.45F, 1.12F);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_WARDEN_ROAR, SoundCategory.PLAYERS, 1.5F, 0.55F);
        } else if (t == 140) {
            sendPhase(player, cs, 3, 1.35F, 1.24F);
            sendFlash(player, cs, 0.82F, 1.3F, 0xFFFF1A2A);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 2.0F, 0.65F);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.6F, 0.7F);
        } else if (t == 200) {
            sendPhase(player, cs, 4, 0.40F, 0.96F);
            int hitCount = Math.max(1, cs.hitCount);
            float heal = Math.min(20.0F, 4.0F + hitCount * 3.5F);
            player.heal(heal);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 120, 1, false, true));
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.2F, 0.6F);
        }

        // Giant Blood Moon Eclipse ring overhead in phases 2-3
        if (t >= 60 && t < 200 && t % 2 == 0) {
            Vec3d moonCenter = c.add(0, 9.0, 0);
            spawnRing(world, moonCenter, 7.5, 42, CRIMSON_RED);
            spawnRing(world, moonCenter, 6.2, 28, CRIMSON_DARK);
            if (t % 4 == 0) {
                world.spawnParticles(ParticleTypes.ENCHANT, moonCenter.x, moonCenter.y - 2.0, moonCenter.z, 24, 5.5, 2.0, 5.5, 0.4);
            }
        }

        // Colossal Crimson Guillotine Sky Beam!
        if (t >= 140 && t < 200) {
            for (int y = 0; y <= 18; y += 2) {
                world.spawnParticles(CRIMSON_RED, c.x, c.y + y, c.z, 18, 2.2, 0.8, 2.2, 0.04);
                world.spawnParticles(CRIMSON_DARK, c.x, c.y + y, c.z, 10, 2.6, 0.8, 2.6, 0.02);
                world.spawnParticles(ParticleTypes.LAVA, c.x, c.y + y * 0.5, c.z, 4, 2.8, 0.5, 2.8, 0.05);
            }
            if ((t - 140) % 12 == 0) {
                sendSlash(player, cs, 1.0F, 1.1F, 0xFFFF2233);
                sendFlash(player, cs, 0.35F, 1.0F, 0xAAFF1122);
                spawnRing(world, c.add(0, 0.6, 0), 9.5, 44, CRIMSON_RED);
                world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 2.0F, 0.48F);
                for (LivingEntity target : getTargets(world, player, c, 13.0)) {
                    target.timeUntilRegen = 0;
                    target.damage(world.getDamageSources().indirectMagic(player, player), 24.0F);
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 120, 1, false, true));
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 1, false, true));
                    cs.hitCount++;
                }
            }
        }

        // Phase 4: crimson lifesteal streams flowing into player
        if (t >= 200 && t % 2 == 0) {
            Vec3d p = player.getPos().add(0, 1.2, 0);
            for (int k = 0; k < 6; k++) {
                double frac = (t - 200) / 20.0;
                Vec3d start = c.add((RANDOM.nextDouble() - 0.5) * 6, RANDOM.nextDouble() * 3 + 0.5, (RANDOM.nextDouble() - 0.5) * 6);
                Vec3d pos = start.lerp(p, Math.min(1.0, frac + RANDOM.nextDouble() * 0.25));
                world.spawnParticles(CRIMSON_RED, pos.x, pos.y, pos.z, 2, 0.1, 0.1, 0.1, 0.01);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. AETHER THUNDERBLADE (200 ticks = 10s)
    // -------------------------------------------------------------------------
    private static void tickAether(ServerWorld world, ServerPlayerEntity player, ActiveCutscene cs) {
        int t = cs.tick;
        Vec3d c = cs.anchor;

        if (t == 1) {
            player.setNoGravity(true);
            sendPhase(player, cs, 1, 0.25F, 1.08F);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 1.2F, 1.2F);
        } else if (t == 60) {
            sendPhase(player, cs, 2, 0.55F, 1.18F);
            world.playSound(null, c.x, c.y + 8, c.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 2.0F, 0.8F);
        } else if (t == 120) {
            sendPhase(player, cs, 3, 0.90F, 1.14F);
        } else if (t == 180) {
            // Dive slam EMP!
            player.setNoGravity(cs.casterHadNoGravity);
            player.setVelocity(0, -1.8, 0);
            player.velocityModified = true;
            sendPhase(player, cs, 4, 1.45F, 1.32F);
            sendFlash(player, cs, 0.95F, 1.4F, 0xFFFFF8AA);
            spawnRing(world, c.add(0, 0.6, 0), 12.0, 72, AETHER_GOLD);
            spawnRing(world, c.add(0, 1.2, 0), 9.0, 60, AETHER_CYAN);
            spawnCosmeticLightning(world, c.x, c.y, c.z);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 2.0F, 0.7F);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.5F, 1.1F);

            for (LivingEntity target : getTargets(world, player, c, 15.0)) {
                target.timeUntilRegen = 0;
                target.damage(world.getDamageSources().indirectMagic(player, player), 38.0F);
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 160, 0, false, false));
                Vec3d push = target.getPos().subtract(c).normalize().multiply(1.3).add(0, 0.75, 0);
                target.setVelocity(push);
                target.velocityModified = true;
            }
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 3, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 200, 1, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 200, 1, false, true));
        }

        // Smoothly levitate during phases 1-3
        if (t < 180) {
            if (t < 50) {
                player.setVelocity(0, 0.14, 0);
            } else {
                player.setVelocity(0, Math.sin(t * 0.18) * 0.03, 0);
            }
            player.velocityModified = true;
            if (t % 3 == 0) {
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getBodyY(0.5), player.getZ(), 8, 1.2, 1.0, 1.2, 0.15);
                world.spawnParticles(t % 6 == 0 ? AETHER_GOLD : AETHER_CYAN, player.getX(), player.getY() + 0.2, player.getZ(), 6, 1.0, 0.2, 1.0, 0.05);
            }
        }

        // Swirling storm vortex cloud overhead
        if (t >= 45 && t < 180 && t % 2 == 0) {
            double r = 8.0 + Math.sin(t * 0.12) * 1.5;
            for (int k = 0; k < 5; k++) {
                double ang = t * 0.35 + k * (Math.PI * 2.0 / 5.0);
                double vx = c.x + Math.cos(ang) * r;
                double vz = c.z + Math.sin(ang) * r;
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, vx, c.y + 10.5, vz, 2, 0.8, 0.3, 0.8, 0.01);
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, vx, c.y + 9.5, vz, 3, 0.5, 0.5, 0.5, 0.1);
            }
            if (t % 20 == 0 && t < 120) {
                world.playSound(null, c.x, c.y + 8, c.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 1.6F, 0.9F + RANDOM.nextFloat() * 0.4F);
            }
        }

        // Rapid auto-lock judgment lightning barrage!
        if (t >= 120 && t < 180 && t % 6 == 0) {
            List<LivingEntity> targets = getTargets(world, player, c, 16.0);
            sendFlash(player, cs, 0.42F, 0.95F, 0xCC99EEFF);
            sendSlash(player, cs, 1.0F, 0.8F, 0xFF55DDFF);
            if (!targets.isEmpty()) {
                LivingEntity pick = targets.get(RANDOM.nextInt(targets.size()));
                spawnCosmeticLightning(world, pick.getX(), pick.getY(), pick.getZ());
                pick.timeUntilRegen = 0;
                pick.damage(world.getDamageSources().indirectMagic(player, player), 22.0F);
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pick.getX(), pick.getBodyY(0.5), pick.getZ(), 18, 0.5, 0.8, 0.5, 0.2);
            } else {
                double ang = RANDOM.nextDouble() * Math.PI * 2.0;
                double dist = 2.0 + RANDOM.nextDouble() * 9.0;
                spawnCosmeticLightning(world, c.x + Math.cos(ang) * dist, c.y, c.z + Math.sin(ang) * dist);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 4. DIMENSIONAL SHATTERER (240 ticks = 12s) — LIGHT-SPEED RIFT SHATTER!
    // -------------------------------------------------------------------------
    private static void tickDimensional(ServerWorld world, ServerPlayerEntity player, ActiveCutscene cs) {
        int t = cs.tick;
        Vec3d c = cs.anchor;

        if (t == 1) {
            // Sudden deep zoom-in entering stopped time
            sendPhase(player, cs, 1, 0.25F, 0.52F);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 2.0F, 0.5F);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.2F, 0.55F);
        } else if (t == 20) {
            // Snap out into Light Speed!
            sendPhase(player, cs, 1, 0.85F, 1.52F);
            sendFlash(player, cs, 0.65F, 1.0F, 0xCCBB66FF);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.4F, 1.8F);
        } else if (t == 40) {
            sendPhase(player, cs, 2, 1.05F, 1.38F);
        } else if (t == 160) {
            // Freeze all 40+ rifts suspended in midair! Eerie dramatic pause!
            sendPhase(player, cs, 3, 0.08F, 0.82F);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.1F, 1.4F);
        } else if (t == 192) {
            // Iconic sword sheath click!
            sendFlash(player, cs, 0.35F, 0.25F, 0xDDFFFFFF);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 1.6F, 2.0F);
            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 2.0F, 1.95F);
        } else if (t == 200) {
            // ALL 40+ DIMENSIONAL RIFTS DETONATE SIMULTANEOUSLY INTO GALAXY SHOCKWAVE!
            sendPhase(player, cs, 4, 1.85F, 1.48F);
            sendFlash(player, cs, 1.0F, 1.9F, 0xFFFFFFFF);
            for (RiftLine rift : cs.rifts) {
                spawnRiftParticles(world, rift.start, rift.end, 16, true);
            }
            spawnRing(world, c.add(0, 1.0, 0), 7.0, 56, DIM_CYAN);
            spawnRing(world, c.add(0, 2.0, 0), 11.0, 72, DIM_MAGENTA);
            spawnRing(world, c.add(0, 3.0, 0), 15.0, 88, DIM_PURPLE);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1.8, c.z, 6, 3.5, 2.0, 3.5, 0.0);
            world.spawnParticles(ParticleTypes.FLASH, c.x, c.y + 2.0, c.z, 6, 3.0, 2.0, 3.0, 0.0);
            world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y + 2.0, c.z, 80, 4.5, 3.5, 4.5, 0.6);

            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 2.2F, 0.75F);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 2.0F, 0.65F);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 2.2F, 0.55F);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.PLAYERS, 2.0F, 0.9F);

            for (LivingEntity target : getTargets(world, player, c, 20.0)) {
                target.timeUntilRegen = 0;
                target.damage(world.getDamageSources().indirectMagic(player, player), 95.0F);
                Vec3d out = target.getPos().subtract(c);
                if (out.lengthSquared() < 0.01) out = new Vec3d(1, 0, 0);
                target.setVelocity(out.normalize().multiply(1.8).add(0, 1.05, 0));
                target.velocityModified = true;
            }
        }

        // Phase 1 swirling crystals around player
        if (t < 40 && t % 2 == 0) {
            for (int k = 0; k < 5; k++) {
                double ang = t * 0.45 + k * (Math.PI * 2.0 / 5.0);
                double r = (t < 20) ? (3.0 - t * 0.08) : (1.6 + (t - 20) * 0.25);
                world.spawnParticles(k % 2 == 0 ? DIM_PURPLE : DIM_CYAN,
                        player.getX() + Math.cos(ang) * r,
                        player.getY() + 1.2 + Math.sin(ang * 2) * 0.6,
                        player.getZ() + Math.sin(ang) * r,
                        2, 0.05, 0.05, 0.05, 0.02);
            }
        }

        // Phase 2: >40 rapid light-speed dimensional rift slashes! (every 3 ticks for 120 ticks = 40 rifts)
        if (t >= 40 && t < 160 && (t - 40) % 3 == 0) {
            List<LivingEntity> targets = getTargets(world, player, c, 18.0);
            Vec3d focus = c.add(0, 1.8, 0);
            if (!targets.isEmpty() && RANDOM.nextFloat() < 0.72F) {
                LivingEntity chosen = targets.get(RANDOM.nextInt(targets.size()));
                focus = chosen.getPos().add(0, chosen.getHeight() * 0.55, 0);
            } else {
                focus = focus.add((RANDOM.nextDouble() - 0.5) * 11.0, (RANDOM.nextDouble() - 0.5) * 5.0, (RANDOM.nextDouble() - 0.5) * 11.0);
            }

            Vec3d dir = new Vec3d(RANDOM.nextDouble() - 0.5, (RANDOM.nextDouble() - 0.5) * 1.15, RANDOM.nextDouble() - 0.5);
            if (dir.lengthSquared() < 0.01) dir = new Vec3d(1, 0.4, 0);
            dir = dir.normalize();
            double halfLen = 4.2 + RANDOM.nextDouble() * 4.8;
            Vec3d start = focus.subtract(dir.multiply(halfLen));
            Vec3d end = focus.add(dir.multiply(halfLen));

            cs.rifts.add(new RiftLine(start, end));
            spawnRiftParticles(world, start, end, 18, false);

            int slashColor = switch (RANDOM.nextInt(3)) {
                case 0 -> 0xFFD966FF;
                case 1 -> 0xFF55F0FF;
                default -> 0xFFFFFFFF;
            };
            sendSlash(player, cs, 1.0F, 0.72F, slashColor);

            float pitch = 1.35F + RANDOM.nextFloat() * 0.65F;
            world.playSound(null, focus.x, focus.y, focus.z, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.1F, pitch);
            world.playSound(null, focus.x, focus.y, focus.z, SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.PLAYERS, 1.0F, pitch);
            world.playSound(null, focus.x, focus.y, focus.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.9F, pitch);
            if ((t - 40) % 12 == 0) {
                world.playSound(null, focus.x, focus.y, focus.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.85F, 1.6F);
            }

            // Rapid light-speed shred damage on enemies in the arena
            if ((t - 40) % 6 == 0) {
                for (LivingEntity target : targets) {
                    target.timeUntilRegen = 0;
                    target.damage(world.getDamageSources().indirectMagic(player, player), 10.0F);
                    world.spawnParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getBodyY(0.5), target.getZ(), 5, 0.3, 0.4, 0.3, 0.12);
                }
            }
        }

        // Phase 3: keep all stored 3D rifts visibly glowing & suspended in mid-air!
        if (t >= 160 && t < 200 && t % 4 == 0) {
            for (int i = 0; i < cs.rifts.size(); i++) {
                if ((i + t / 4) % 2 == 0) {
                    RiftLine rift = cs.rifts.get(i);
                    spawnRiftParticles(world, rift.start, rift.end, 6, false);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Geometry & VFX Helpers
    // -------------------------------------------------------------------------
    private static void spawnCosmeticLightning(ServerWorld world, double x, double y, double z) {
        LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world);
        if (lightning != null) {
            lightning.refreshPositionAfterTeleport(x, y, z);
            lightning.setCosmetic(true);
            world.spawnEntity(lightning);
        }
    }

    private static void spawnRing(ServerWorld world, Vec3d center, double radius, int points, ParticleEffect effect) {
        for (int i = 0; i < points; i++) {
            double ang = (i / (double) points) * Math.PI * 2.0;
            world.spawnParticles(effect,
                    center.x + Math.cos(ang) * radius,
                    center.y,
                    center.z + Math.sin(ang) * radius,
                    1, 0.04, 0.04, 0.04, 0.01);
        }
    }

    private static void spawnCrescentWave(ServerWorld world, Vec3d center, Vec3d forward, double radius, double tilt, ParticleEffect dust, ParticleEffect core) {
        Vec3d right = forward.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d up = new Vec3d(0, 1, 0);
        for (int i = -14; i <= 14; i++) {
            double a = (i / 14.0) * 1.1;
            Vec3d offset = right.multiply(Math.sin(a) * radius)
                    .add(forward.multiply(Math.cos(a) * radius * 0.45))
                    .add(up.multiply(Math.sin(a) * radius * tilt));
            Vec3d pos = center.add(offset);
            world.spawnParticles(dust, pos.x, pos.y, pos.z, 3, 0.12, 0.12, 0.12, 0.02);
            world.spawnParticles(core, pos.x, pos.y, pos.z, 1, 0.05, 0.05, 0.05, 0.03);
        }
    }

    private static void spawnRiftParticles(ServerWorld world, Vec3d start, Vec3d end, int steps, boolean shatterBurst) {
        for (int i = 0; i <= steps; i++) {
            double frac = i / (double) Math.max(1, steps);
            Vec3d pos = start.lerp(end, frac);
            if (shatterBurst) {
                world.spawnParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 2, 0.25, 0.25, 0.25, 0.35);
                world.spawnParticles(i % 2 == 0 ? DIM_MAGENTA : DIM_CYAN, pos.x, pos.y, pos.z, 3, 0.3, 0.3, 0.3, 0.18);
                world.spawnParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y, pos.z, 2, 0.2, 0.2, 0.2, 0.4);
            } else {
                ParticleEffect p = (i % 4 == 0) ? DIM_WHITE : (i % 3 == 0 ? DIM_CYAN : (i % 2 == 0 ? DIM_MAGENTA : DIM_PURPLE));
                world.spawnParticles(p, pos.x, pos.y, pos.z, 1, 0.03, 0.03, 0.03, 0.0);
                if (i % 5 == 0) {
                    world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 1, 0.08, 0.08, 0.08, 0.06);
                }
            }
        }
    }

    private record RiftLine(Vec3d start, Vec3d end) {}

    private static class ActiveCutscene {
        final UUID playerUuid;
        final RegistryKey<World> worldKey;
        final byte swordType;
        final int totalTicks;
        final Vec3d anchor;
        final Vec3d forward;
        final boolean casterHadNoGravity;
        final Set<UUID> frozenMobs = new HashSet<>();
        final List<RiftLine> rifts = new ArrayList<>();
        int tick = 0;
        int phase = 1;
        int hitCount = 0;

        ActiveCutscene(UUID playerUuid, RegistryKey<World> worldKey, byte swordType, int totalTicks, Vec3d anchor, Vec3d forward, boolean casterHadNoGravity) {
            this.playerUuid = playerUuid;
            this.worldKey = worldKey;
            this.swordType = swordType;
            this.totalTicks = totalTicks;
            this.anchor = anchor;
            this.forward = forward;
            this.casterHadNoGravity = casterHadNoGravity;
        }
    }
}
