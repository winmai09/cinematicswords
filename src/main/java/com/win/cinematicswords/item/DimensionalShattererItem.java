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

public class DimensionalShattererItem extends BaseCinematicSwordItem {
    public DimensionalShattererItem(ToolMaterial material, Item.Settings settings) {
        super(material, settings, CutscenePayload.SWORD_DIMENSIONAL, 420, 25, "tooltip.cinematicswords.dimensional", Formatting.LIGHT_PURPLE);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getBodyY(0.55), target.getZ(), 14, 0.45, 0.5, 0.45, 0.12);
            serverWorld.spawnParticles(ParticleTypes.END_ROD, target.getX(), target.getBodyY(0.55), target.getZ(), 6, 0.3, 0.4, 0.3, 0.08);
            serverWorld.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.55F, 1.9F);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 60, 0, false, false));
        }
        return super.postHit(stack, target, attacker);
    }
}
