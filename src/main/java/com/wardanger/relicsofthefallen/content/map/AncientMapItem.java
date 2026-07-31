package com.wardanger.relicsofthefallen.content.map;

import com.wardanger.relicsofthefallen.registry.ModDataComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

public final class AncientMapItem extends MapItem {
    private static final int SEARCH_RADIUS_IN_CHUNKS = 96;
    private static final byte MAP_ZOOM = 2;

    public AncientMapItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.has(DataComponents.MAP_ID)) {
            return InteractionResult.PASS;
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        if (!serverLevel.dimension().equals(Level.OVERWORLD)) {
            player.sendSystemMessage(Component.translatable("message.relicsofthefallen.ancient_map.overworld_only"));
            return InteractionResult.FAIL;
        }

        return revealNearest(serverLevel, player, stack, true)
                ? InteractionResult.SUCCESS_SERVER
                : InteractionResult.FAIL;
    }

    @Override
    public void inventoryTick(
            ItemStack stack,
            ServerLevel level,
            Entity owner,
            @Nullable EquipmentSlot slot
    ) {
        super.inventoryTick(stack, level, owner, slot);
        if (stack.has(DataComponents.MAP_ID)
                || stack.getOrDefault(ModDataComponents.ANCIENT_MAP_AUTO_REVEAL_ATTEMPTED.get(), false)
                || !(owner instanceof ServerPlayer player)
                || slot == null
                || slot.getType() != EquipmentSlot.Type.HAND
                || !level.dimension().equals(Level.OVERWORLD)) {
            return;
        }

        stack.set(ModDataComponents.ANCIENT_MAP_AUTO_REVEAL_ATTEMPTED.get(), true);
        revealNearest(level, player, stack, false);
    }

    private boolean revealNearest(
            ServerLevel level,
            Player player,
            ItemStack stack,
            boolean notifyFailure
    ) {
        // Only the Fallen King Hall exists in this release. Avoid two pointless
        // searches through the still-empty future legend tags.
        Legend legend = Legend.FALLEN_KING;
        BlockPos target = level.findNearestMapStructure(
                legend.destination(),
                player.blockPosition(),
                SEARCH_RADIUS_IN_CHUNKS,
                false
        );
        if (target == null) {
            if (notifyFailure) {
                player.sendSystemMessage(Component.translatable("message.relicsofthefallen.ancient_map.no_destination"));
            }
            return false;
        }

        LegendProgressSavedData progress = LegendProgressSavedData.get(level);
        reveal(level, player, stack, target, legend, progress);
        return true;
    }

    private void reveal(
            ServerLevel level,
            Player player,
            ItemStack stack,
            BlockPos target,
            Legend legend,
            LegendProgressSavedData progress
    ) {
        MapItemSavedData mapData = MapItemSavedData.createFresh(
                target.getX(),
                target.getZ(),
                MAP_ZOOM,
                true,
                true,
                level.dimension()
        );
        MapId mapId = level.getFreeMapId();
        level.setMapData(mapId, mapData);
        stack.set(DataComponents.MAP_ID, mapId);
        MapItem.renderBiomePreviewMap(level, stack);
        MapItemSavedData lockedMapData = MapItem.getSavedData(mapId, level).locked();
        lockedMapData.setDirty();
        level.setMapData(mapId, lockedMapData);
        stack.set(
                ModDataComponents.ANCIENT_MAP_TARGET.get(),
                new AncientMapTarget(legend.id(), level.dimension().identifier(), target)
        );

        MapItemSavedData.addTargetDecoration(stack, target, legend.id().getPath(), legend.decoration());

        progress.markDiscovered(player.getUUID(), legend);
        player.awardStat(Stats.ITEM_USED.get(this));
        level.playSound(
                null,
                player,
                SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                player.getSoundSource(),
                1.0F,
                0.85F
        );

        Component revealed = Component.translatable(
                "message.relicsofthefallen.ancient_map.revealed",
                Component.translatable(legend.translationKey())
        );
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(revealed, true);
        } else {
            player.sendSystemMessage(revealed);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag flag
    ) {
        AncientMapTarget target = stack.get(ModDataComponents.ANCIENT_MAP_TARGET.get());
        if (target == null) {
            tooltip.accept(Component.translatable("tooltip.relicsofthefallen.ancient_map.dormant").withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("tooltip.relicsofthefallen.ancient_map.use").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        Legend.byId(target.legend()).ifPresentOrElse(
                legend -> tooltip.accept(Component.translatable(
                        "tooltip.relicsofthefallen.ancient_map.destination",
                        Component.translatable(legend.translationKey()).withStyle(ChatFormatting.GOLD)
                ).withStyle(ChatFormatting.GRAY)),
                () -> tooltip.accept(Component.translatable("tooltip.relicsofthefallen.ancient_map.unknown").withStyle(ChatFormatting.GRAY))
        );

        if (flag.isAdvanced()) {
            tooltip.accept(Component.literal(
                    target.position().getX() + ", " + target.position().getY() + ", " + target.position().getZ()
            ).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.ANCIENT_MAP_TARGET.get()) || super.isFoil(stack);
    }
}
