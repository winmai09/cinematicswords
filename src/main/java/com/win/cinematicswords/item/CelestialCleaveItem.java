package com.win.cinematicswords.item;

import com.win.cinematicswords.network.CutscenePayload;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;

public class CelestialCleaveItem extends BaseCinematicSwordItem {
    public CelestialCleaveItem(ToolMaterial material, Item.Settings settings) {
        super(material, settings, CutscenePayload.SWORD_CELESTIAL, 340, 20, "tooltip.cinematicswords.celestial", Formatting.AQUA);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.END_ROD, target.getX(), target.getBodyY(0.55), target.getZ(), 10, 0.35, 0.45, 0.35, 0.08);
            serverWorld.spawnParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getBodyY(0.55), target.getZ(), 1, 0, 0, 0, 0);
            serverWorld.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.8F, 1.5F);
            attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 0, false, false));
        }
        return super.postHit(stack, target, attacker);
    }
}
