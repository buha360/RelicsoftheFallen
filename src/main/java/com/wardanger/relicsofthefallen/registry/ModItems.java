package com.wardanger.relicsofthefallen.registry;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.map.AncientMapItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelicsOfTheFallen.MOD_ID);

    public static final DeferredItem<AncientMapItem> ANCIENT_MAP = ITEMS.registerItem(
            "ancient_map",
            AncientMapItem::new,
            properties -> properties.stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<Item> EXCALIBUR = ITEMS.registerItem(
            "excalibur",
            Item::new,
            properties -> properties
                    .sword(ToolMaterial.NETHERITE, 5.0F, -2.2F)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
    );

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
