package com.win.cinematicswords.item;

import com.win.cinematicswords.network.CutscenePayload;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import org.joml.Vector3f;

public class CrimsonEclipseItem extends BaseCinematicSwordItem {
    private static final DustParticleEffect BLOOD_DUST = new DustParticleEffect(new Vector3f(0.88F, 0.07F, 0.14F), 1.4F);

    public CrimsonEclipseItem(ToolMaterial material, Item.Settings settings) {
        super(material, settings, CutscenePayload.SWORD_CRIMSON, 380, 22, "tooltip.cinematicswords.crimson", Formatting.RED);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(BLOOD_DUST, target.getX(), target.getBodyY(0.55), target.getZ(), 14, 0.4, 0.5, 0.4, 0.05);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 80, 1, false, true));
            attacker.heal(1.5F);
            serverWorld.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.PLAYERS, 0.7F, 1.3F);
        }
        return super.postHit(stack, target, attacker);
    }
}
