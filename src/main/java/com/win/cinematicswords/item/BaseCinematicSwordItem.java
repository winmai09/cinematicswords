package com.win.cinematicswords.item;

import com.win.cinematicswords.server.CutsceneManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

public abstract class BaseCinematicSwordItem extends SwordItem {
    private final byte swordType;
    private final int cooldownTicks;
    private final int durabilityCost;
    private final String tooltipKeyPrefix;
    private final Formatting accentColor;

    protected BaseCinematicSwordItem(
            ToolMaterial material,
            Item.Settings settings,
            byte swordType,
            int cooldownTicks,
            int durabilityCost,
            String tooltipKeyPrefix,
            Formatting accentColor
    ) {
        super(material, settings);
        this.swordType = swordType;
        this.cooldownTicks = cooldownTicks;
        this.durabilityCost = durabilityCost;
        this.tooltipKeyPrefix = tooltipKeyPrefix;
        this.accentColor = accentColor;
    }

    public byte getSwordType() {
        return this.swordType;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(stack);
        }

        if (user instanceof ServerPlayerEntity serverPlayer) {
            if (CutsceneManager.isInCutscene(serverPlayer.getUuid())) {
                serverPlayer.sendMessage(Text.translatable("msg.cinematicswords.busy").formatted(Formatting.RED), true);
                return TypedActionResult.fail(stack);
            }
            if (serverPlayer.getItemCooldownManager().isCoolingDown(this)) {
                return TypedActionResult.fail(stack);
            }

            CutsceneManager.startCutscene(serverPlayer, this.swordType);
            if (!serverPlayer.isCreative()) {
                stack.damage(this.durabilityCost, serverPlayer, LivingEntity.getSlotForHand(hand));
                serverPlayer.getItemCooldownManager().set(this, this.cooldownTicks);
            } else {
                serverPlayer.getItemCooldownManager().set(this, 40);
            }
            return TypedActionResult.success(stack, false);
        }
        return TypedActionResult.pass(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.cinematicswords.right_click").formatted(Formatting.GOLD, Formatting.BOLD));
        tooltip.add(Text.translatable(this.tooltipKeyPrefix + ".1").formatted(this.accentColor));
        tooltip.add(Text.translatable(this.tooltipKeyPrefix + ".2").formatted(Formatting.GRAY));
        super.appendTooltip(stack, context, tooltip, type);
    }
}
