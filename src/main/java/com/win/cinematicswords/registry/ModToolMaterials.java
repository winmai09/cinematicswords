package com.win.cinematicswords.registry;

import com.google.common.base.Suppliers;
import net.minecraft.block.Block;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;

import java.util.function.Supplier;

public enum ModToolMaterials implements ToolMaterial {
    CELESTIAL(5500, 12.0F, 14.0F, 28, () -> Ingredient.ofItems(Items.DIAMOND, Items.GOLD_INGOT)),
    CRIMSON(5800, 11.0F, 16.0F, 26, () -> Ingredient.ofItems(Items.REDSTONE_BLOCK, Items.OBSIDIAN)),
    AETHER(5400, 13.0F, 13.0F, 30, () -> Ingredient.ofItems(Items.GOLD_INGOT, Items.COPPER_INGOT)),
    DIMENSIONAL(6666, 15.0F, 18.0F, 32, () -> Ingredient.ofItems(Items.AMETHYST_SHARD, Items.ECHO_SHARD));

    private final int durability;
    private final float miningSpeed;
    private final float attackDamage;
    private final int enchantability;
    private final Supplier<Ingredient> repairIngredient;

    ModToolMaterials(int durability, float miningSpeed, float attackDamage, int enchantability, Supplier<Ingredient> repairIngredient) {
        this.durability = durability;
        this.miningSpeed = miningSpeed;
        this.attackDamage = attackDamage;
        this.enchantability = enchantability;
        this.repairIngredient = Suppliers.memoize(repairIngredient::get);
    }

    @Override
    public int getDurability() {
        return this.durability;
    }

    @Override
    public float getMiningSpeedMultiplier() {
        return this.miningSpeed;
    }

    @Override
    public float getAttackDamage() {
        return this.attackDamage;
    }

    @Override
    public TagKey<Block> getInverseTag() {
        return BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
    }

    @Override
    public int getEnchantability() {
        return this.enchantability;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return this.repairIngredient.get();
    }
}
