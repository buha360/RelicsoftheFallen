package com.wardanger.relicsofthefallen.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import net.minecraft.client.KeyMapping;

public final class ModKeyMappings {
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(RelicsOfTheFallen.id("abilities"));

    public static final KeyMapping EXCALIBUR_SWEEP = new KeyMapping(
            "key.relicsofthefallen.excalibur_sweep",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_V,
            CATEGORY
    );

    private ModKeyMappings() {
    }
}
