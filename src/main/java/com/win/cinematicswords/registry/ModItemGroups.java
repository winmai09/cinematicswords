package com.win.cinematicswords.registry;

import com.win.cinematicswords.CinematicSwordsMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ModItemGroups {
    public static final ItemGroup CINEMATIC_SWORDS_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            Identifier.of(CinematicSwordsMod.MOD_ID, "main"),
            FabricItemGroup.builder()
                    .icon(() -> new ItemStack(ModItems.DIMENSIONAL_SHATTERER))
                    .displayName(Text.translatable("itemGroup.cinematicswords.main"))
                    .entries((displayContext, entries) -> {
                        entries.add(ModItems.CELESTIAL_CLEAVE);
                        entries.add(ModItems.CRIMSON_ECLIPSE);
                        entries.add(ModItems.AETHER_THUNDERBLADE);
                        entries.add(ModItems.DIMENSIONAL_SHATTERER);
                    })
                    .build()
    );

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(ModItems.CELESTIAL_CLEAVE);
            entries.add(ModItems.CRIMSON_ECLIPSE);
            entries.add(ModItems.AETHER_THUNDERBLADE);
            entries.add(ModItems.DIMENSIONAL_SHATTERER);
        });
    }
}
