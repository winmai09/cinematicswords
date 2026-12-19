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

public class AetherThunderbladeItem extends BaseCinematicSwordItem {
    public AetherThunderbladeItem(ToolMaterial material, Item.Settings settings) {
        super(material, settings, CutscenePayload.SWORD_AETHER, 340, 20, "tooltip.cinematicswords.aether", Formatting.YELLOW);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getBodyY(0.55), target.getZ(), 16, 0.35, 0.55, 0.35, 0.16);
            serverWorld.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 0.5F, 1.8F);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1, false, true));
            attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1, false, false));
        }
        return super.postHit(stack, target, attacker);
    }
}
