package com.win.cinematicswords.registry;

import com.win.cinematicswords.CinematicSwordsMod;
import com.win.cinematicswords.item.AetherThunderbladeItem;
import com.win.cinematicswords.item.CelestialCleaveItem;
import com.win.cinematicswords.item.CrimsonEclipseItem;
import com.win.cinematicswords.item.DimensionalShattererItem;
import net.minecraft.item.Item;
import net.minecraft.item.SwordItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class ModItems {
    public static final Item CELESTIAL_CLEAVE = register(
            "celestial_cleave",
            new CelestialCleaveItem(
                    ModToolMaterials.CELESTIAL,
                    new Item.Settings()
                            .maxCount(1)
                            .fireproof()
                            .rarity(Rarity.EPIC)
                            .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.CELESTIAL, 3, -2.2F))
            )
    );

    public static final Item CRIMSON_ECLIPSE = register(
            "crimson_eclipse",
            new CrimsonEclipseItem(
                    ModToolMaterials.CRIMSON,
                    new Item.Settings()
                            .maxCount(1)
                            .fireproof()
                            .rarity(Rarity.EPIC)
                            .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.CRIMSON, 3, -2.6F))
            )
    );

    public static final Item AETHER_THUNDERBLADE = register(
            "aether_thunderblade",
            new AetherThunderbladeItem(
                    ModToolMaterials.AETHER,
                    new Item.Settings()
                            .maxCount(1)
                            .fireproof()
                            .rarity(Rarity.EPIC)
                            .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.AETHER, 3, -1.8F))
            )
    );

    public static final Item DIMENSIONAL_SHATTERER = register(
            "dimensional_shatterer",
            new DimensionalShattererItem(
                    ModToolMaterials.DIMENSIONAL,
                    new Item.Settings()
                            .maxCount(1)
                            .fireproof()
                            .rarity(Rarity.EPIC)
                            .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.DIMENSIONAL, 3, -2.1F))
            )
    );

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(CinematicSwordsMod.MOD_ID, name), item);
    }

    public static void register() {
        CinematicSwordsMod.LOGGER.info("[Cinematic Swords] Registered 4 legendary swords.");
    }
}
