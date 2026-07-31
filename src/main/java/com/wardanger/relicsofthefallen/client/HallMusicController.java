package com.wardanger.relicsofthefallen.client;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.arena.ArenaControllerBlock;
import com.wardanger.relicsofthefallen.content.arena.ArenaControllerBlockEntity;
import com.wardanger.relicsofthefallen.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/** Selects the Hall's streamed score while the local player is inside its footprint. */
@EventBusSubscriber(modid = RelicsOfTheFallen.MOD_ID, value = Dist.CLIENT)
public final class HallMusicController {
    private static final int SCAN_INTERVAL = 10;
    private static final int CONTROLLER_CHUNK_RADIUS = 5;
    private static final int FADE_OUT_TICKS = 40;
    private static final int FADE_IN_TICKS = 50;
    private static final Music HALL_MUSIC = new Music(
            ModSounds.FALLEN_KING_HALL_MUSIC,
            0,
            0,
            true
    );

    private static int scanTicker;
    private static boolean targetInsideHall;
    private static boolean hallMusicSelected;
    private static float transitionGain = 1.0F;

    private HallMusicController() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            resetTransition(minecraft);
            return;
        }

        if (++scanTicker < SCAN_INTERVAL) {
            tickTransition(minecraft);
            return;
        }
        scanTicker = 0;

        targetInsideHall = findNearbyHall(minecraft);
        tickTransition(minecraft);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void selectHallMusic(SelectMusicEvent event) {
        if (hallMusicSelected) {
            // A structure-specific score should win over biome/dimension music.
            event.overrideMusic(HALL_MUSIC);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        // Client ticks are not guaranteed once the world starts unloading. Clear
        // the streamed Hall track before the title screen can select menu music.
        hardReset(Minecraft.getInstance());
    }

    private static void tickTransition(Minecraft minecraft) {
        if (targetInsideHall != hallMusicSelected) {
            transitionGain = Math.max(0.0F, transitionGain - 1.0F / FADE_OUT_TICKS);
            applyMusicGain(minecraft);
            if (transitionGain <= 0.0F) {
                // Swap tracks only at silence, so neither the vanilla score nor the
                // Hall theme is cut off audibly at the structure boundary.
                minecraft.getMusicManager().stopPlaying();
                hallMusicSelected = targetInsideHall;
                if (hallMusicSelected) {
                    minecraft.getMusicManager().startPlaying(HALL_MUSIC);
                }
            }
        } else if (transitionGain < 1.0F) {
            transitionGain = Math.min(1.0F, transitionGain + 1.0F / FADE_IN_TICKS);
            applyMusicGain(minecraft);
        }
    }

    private static void applyMusicGain(Minecraft minecraft) {
        float smoothGain = transitionGain * transitionGain * (3.0F - 2.0F * transitionGain);
        minecraft.getSoundManager().updateCategoryVolume(
                SoundSource.MUSIC,
                minecraft.getMusicVolume() * smoothGain
        );
    }

    private static void resetTransition(Minecraft minecraft) {
        if (hallMusicSelected || targetInsideHall || transitionGain < 1.0F) {
            hardReset(minecraft);
        } else {
            // Also catches a stale SoundManager/MusicManager state after an
            // interrupted disconnect, even when our local flags were cleared.
            minecraft.getMusicManager().stopPlaying(HALL_MUSIC);
        }
    }

    private static void hardReset(Minecraft minecraft) {
        minecraft.getMusicManager().stopPlaying(HALL_MUSIC);
        hallMusicSelected = false;
        targetInsideHall = false;
        transitionGain = 1.0F;
        scanTicker = 0;
        minecraft.getSoundManager().updateCategoryVolume(SoundSource.MUSIC, minecraft.getMusicVolume());
    }

    private static boolean findNearbyHall(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return false;
        }

        ChunkPos playerChunk = minecraft.player.chunkPosition();
        for (int chunkX = playerChunk.x() - CONTROLLER_CHUNK_RADIUS;
             chunkX <= playerChunk.x() + CONTROLLER_CHUNK_RADIUS;
             chunkX++) {
            for (int chunkZ = playerChunk.z() - CONTROLLER_CHUNK_RADIUS;
                 chunkZ <= playerChunk.z() + CONTROLLER_CHUNK_RADIUS;
                 chunkZ++) {
                if (!minecraft.level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                for (var blockEntity : minecraft.level.getChunk(chunkX, chunkZ).getBlockEntities().values()) {
                    if (blockEntity instanceof ArenaControllerBlockEntity controller
                            && isInsideHall(minecraft.player, controller.getBlockPos(), controller.getBlockState())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isInsideHall(Player player, BlockPos controllerPos, BlockState controllerState) {
        double relativeY = player.getY() - controllerPos.getY();
        if (relativeY < -3.0 || relativeY > 15.0
                || !controllerState.hasProperty(ArenaControllerBlock.FACING)) {
            return false;
        }

        Direction facing = controllerState.getValue(ArenaControllerBlock.FACING);
        Direction right = facing.getClockWise();
        double relativeX = player.getX() - (controllerPos.getX() + 0.5);
        double relativeZ = player.getZ() - (controllerPos.getZ() + 0.5);
        double forward = relativeX * facing.getStepX() + relativeZ * facing.getStepZ();
        double lateral = relativeX * right.getStepX() + relativeZ * right.getStepZ();

        return inRegion(lateral, forward, 11.5, -22.5, 8.5)
                || inRegion(lateral, forward, 8.5, -39.5, -22.0)
                || inRegion(lateral, forward, 7.5, -55.0, -39.0);
    }

    private static boolean inRegion(
            double lateral,
            double forward,
            double halfWidth,
            double minimumForward,
            double maximumForward
    ) {
        return Math.abs(lateral) <= halfWidth
                && forward >= minimumForward
                && forward <= maximumForward;
    }
}
