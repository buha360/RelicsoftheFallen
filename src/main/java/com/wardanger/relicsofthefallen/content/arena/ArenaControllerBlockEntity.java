package com.wardanger.relicsofthefallen.content.arena;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wardanger.relicsofthefallen.content.boss.FallenKingBoss;
import com.wardanger.relicsofthefallen.content.boss.FallenSubject;
import com.wardanger.relicsofthefallen.registry.ModBlockEntities;
import com.wardanger.relicsofthefallen.registry.ModBlocks;
import com.wardanger.relicsofthefallen.registry.ModEntities;
import com.wardanger.relicsofthefallen.content.decor.RoyalWallBannerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.LinkedHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class ArenaControllerBlockEntity extends BlockEntity {
    private static final int INTRO_LENGTH = 265;
    private static final int PLAYER_CHECK_INTERVAL = 10;
    private static final int CURRENT_FALLEN_SUBJECT_ROSTER_VERSION = 2;
    private static final int CURRENT_ROYAL_BANNER_VERSION = 1;
    private static final int[][] RITUAL_DUST = {
            {7, -16}, {-7, -15}, {-4, -12}, {6, -10}, {-6, -6}, {7, 0}, {-7, 2},
            {6, 4}, {-6, 4}, {6, 7}, {-6, 7}
    };
    // min lateral, max lateral, min forward, max forward, min dy, max dy
    private static final int[][] HALL_INTERIOR_REGIONS = {
            {-10, 10, -21, 7, 1, 13}, // boss room
            {-7, 7, -38, -24, 1, 10}, // antechamber
            {-6, 6, -52, -41, 1, 10}  // entrance hall
    };
    // lateral offset, forward offset, trim index. Two guards occupy the
    // entrance hall and three form a second line in the antechamber.
    private static final int[][] FALLEN_SUBJECT_SPAWNS = {
            {-3, -48, 0}, {3, -48, 1},
            {-4, -34, 2}, {4, -34, 3}, {-4, -28, 0}
    };
    // lateral offset, forward offset, height above the controller. The first
    // pair flanks the throne; the other pairs sit on columns two and four.
    private static final int[][] ROYAL_BANNER_POSITIONS = {
            {3, 6, 6}, {-3, 6, 6},
            {7, -13, 6}, {-7, -13, 6},
            {7, -3, 6}, {-7, -3, 6}
    };

    private Phase phase = Phase.DORMANT;
    private int introTicks;
    private boolean naturalGrowthSanitized;
    private boolean bossSpawned;
    private boolean bossSpawnHeightCorrected;
    private boolean fallenSubjectsSpawned;
    private int fallenSubjectRosterVersion;
    private int royalBannerVersion;
    private final Map<BlockPos, BlockState> restorationSnapshot = new LinkedHashMap<>();

    public ArenaControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARENA_CONTROLLER.get(), pos, state);
    }

    public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, ArenaControllerBlockEntity controller) {
        if (level.getGameTime() % PLAYER_CHECK_INTERVAL == 0) {
            controller.sanitizeNaturalGrowth(level, pos, state);
            controller.maintainRitualDetails(level, pos, state);
            controller.migrateFallenSubjectRoster(level, pos, state);
            controller.migrateRoyalBanners(level, pos, state);
            controller.spawnFallenSubjectsIfNeeded(level, pos, state);
            controller.purgeOtherHostiles(level, pos, state);
            controller.correctLegacyBossSpawnHeight(level, pos, state);
        }

        if (controller.phase == Phase.DORMANT) {
            if (level.getGameTime() % PLAYER_CHECK_INTERVAL == 0) {
                controller.tryStartIntro(level, pos, state);
            }
            return;
        }

        if (controller.phase == Phase.AWAITING_BOSS) {
            if (!controller.bossSpawned && level.getGameTime() % 20 == 0) {
                controller.spawnBossIfNeeded(level, pos, state);
                if (controller.bossSpawned) {
                    controller.phase = Phase.BOSS_ACTIVE;
                    controller.setChanged();
                }
            }
            return;
        }

        if (controller.phase != Phase.RESTORING) {
            return;
        }

        controller.introTicks++;
        controller.runIntroStep(level, pos, state);
        if (controller.introTicks >= INTRO_LENGTH) {
            controller.returnToRuins(level, pos);
            controller.phase = controller.bossSpawned ? Phase.BOSS_ACTIVE : Phase.AWAITING_BOSS;
            controller.setChanged();
        } else if (controller.introTicks % 20 == 0) {
            controller.setChanged();
        }
    }

    private void tryStartIntro(ServerLevel level, BlockPos pos, BlockState state) {
        List<ServerPlayer> players = playersInArena(level, pos, state);
        if (players.isEmpty()) {
            return;
        }

        phase = Phase.RESTORING;
        introTicks = 0;
        restorationSnapshot.clear();
        level.setBlock(pos, state.setValue(ArenaControllerBlock.ACTIVE, true), Block.UPDATE_ALL);
        // A breath and a spell-like swell introduce the vision without the
        // metallic trial-spawner clang used by the first prototype.
        level.playSound(null, pos, SoundEvents.BREEZE_INHALE, SoundSource.AMBIENT, 1.0F, 0.72F);
        level.playSound(null, pos, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.AMBIENT, 0.72F, 0.88F);
        showMessage(players, "message.relicsofthefallen.arena.echo_stirs", true);
        setChanged();
    }

    private void runIntroStep(ServerLevel level, BlockPos pos, BlockState state) {
        if (introTicks == 25) {
            restoreThrough(level, pos, state, -14);
            announceRestoration(level, pos, state, -14, 0.78F);
        } else if (introTicks == 60) {
            restoreThrough(level, pos, state, -8);
            announceRestoration(level, pos, state, -8, 0.90F);
        } else if (introTicks == 95) {
            restoreThrough(level, pos, state, -2);
            announceRestoration(level, pos, state, -2, 1.02F);
        } else if (introTicks == 130) {
            restoreThrough(level, pos, state, 8);
            announceRestoration(level, pos, state, 8, 1.16F);
            celebrateRestoredGlory(level, pos, state);
            showMessage(playersInArena(level, pos, state), "message.relicsofthefallen.arena.glory_restored", true);
        } else if (introTicks == 230) {
            returnToRuins(level, pos);
        } else if (introTicks == 238) {
            playDreadPulse(level, pos, 0.68F, 1.15F);
        } else if (introTicks == 246) {
            playDreadPulse(level, pos, 0.56F, 1.35F);
        } else if (introTicks == 250) {
            focusThrone(level, pos, state);
            spawnBossIfNeeded(level, pos, state);
            showMessage(playersInArena(level, pos, state), "message.relicsofthefallen.arena.focus_throne", true);
        }
    }

    private static void announceRestoration(
            ServerLevel level,
            BlockPos pos,
            BlockState controllerState,
            int waveForward,
            float pitch
    ) {
        Direction facing = arenaFacing(level, pos, controllerState);
        Direction right = facing.getClockWise();
        double waveX = pos.getX() + 0.5 + waveForward * facing.getStepX();
        double waveZ = pos.getZ() + 0.5 + waveForward * facing.getStepZ();
        // Air and rune-like movement make the room feel as though it is waking
        // up. The rising pitch follows the four visual restoration waves.
        level.playSound(null, waveX, pos.getY() + 4.0, waveZ,
                SoundEvents.BREEZE_WHIRL, SoundSource.AMBIENT, 0.78F, pitch);
        level.playSound(null, waveX, pos.getY() + 3.0, waveZ,
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.AMBIENT, 0.42F, 0.82F + (pitch - 0.78F) * 0.35F);
        for (int lateral = -10; lateral <= 10; lateral += 2) {
            double x = pos.getX() + 0.5 + waveForward * facing.getStepX() + lateral * right.getStepX();
            double z = pos.getZ() + 0.5 + waveForward * facing.getStepZ() + lateral * right.getStepZ();
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, pos.getY() + 1.1, z, 8, 0.35, 1.8, 0.35, 0.015);
            level.sendParticles(ParticleTypes.END_ROD, x, pos.getY() + 2.4, z, 3, 0.25, 1.1, 0.25, 0.01);
        }
    }

    private static void celebrateRestoredGlory(ServerLevel level, BlockPos pos, BlockState controllerState) {
        Direction facing = arenaFacing(level, pos, controllerState);
        double x = pos.getX() + 0.5 + 4.0 * facing.getStepX();
        double z = pos.getZ() + 0.5 + 4.0 * facing.getStepZ();
        level.playSound(null, x, pos.getY() + 5.0, z,
                SoundEvents.TOTEM_USE, SoundSource.AMBIENT, 0.82F, 1.12F);
        level.playSound(null, x, pos.getY() + 5.0, z,
                SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.AMBIENT, 0.95F, 0.92F);
    }

    private static void playDreadPulse(ServerLevel level, BlockPos pos, float pitch, float volume) {
        level.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, volume, pitch);
    }

    private static void focusThrone(ServerLevel level, BlockPos pos, BlockState controllerState) {
        Direction facing = arenaFacing(level, pos, controllerState);
        double x = pos.getX() + 0.5 + 4.0 * facing.getStepX();
        double z = pos.getZ() + 0.5 + 4.0 * facing.getStepZ();
        level.playSound(null, x, pos.getY() + 2.0, z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.55F, 0.55F);
        level.sendParticles(ParticleTypes.SOUL, x, pos.getY() + 2.2, z, 70, 1.2, 2.2, 1.2, 0.015);
        level.sendParticles(ParticleTypes.END_ROD, x, pos.getY() + 2.8, z, 32, 0.8, 1.7, 0.8, 0.01);
    }

    private void spawnBossIfNeeded(ServerLevel level, BlockPos origin, BlockState controllerState) {
        if (bossSpawned || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }

        Direction facing = arenaFacing(level, origin, controllerState);
        // The seven-block yellow runner is one block above the controller-floor
        // marker, so the boss's feet must start on the block above the wool.
        BlockPos spawnPos = origin.relative(facing, 4).above(2);
        AABB nearbyThrone = new AABB(spawnPos).inflate(10.0, 6.0, 10.0);
        List<FallenKingBoss> existingBosses = level.getEntitiesOfClass(
                FallenKingBoss.class,
                nearbyThrone,
                FallenKingBoss::isAlive
        );
        if (!existingBosses.isEmpty()) {
            FallenKingBoss existingBoss = existingBosses.get(0);
            existingBoss.setArenaAnchor(origin, facing);
            existingBoss.snapTo(spawnPos, facing.getOpposite().toYRot(), 0.0F);
            bossSpawned = true;
            bossSpawnHeightCorrected = true;
            setChanged();
            return;
        }

        FallenKingBoss boss = ModEntities.FALLEN_KING.get().create(level, EntitySpawnReason.EVENT);
        if (boss == null) {
            return;
        }

        boss.setArenaAnchor(origin, facing);
        boss.snapTo(spawnPos, facing.getOpposite().toYRot(), 0.0F);
        boss.setHealth(boss.getMaxHealth());
        if (level.addFreshEntity(boss)) {
            bossSpawned = true;
            bossSpawnHeightCorrected = true;
            setChanged();
        }
    }

    /** Places the King's surviving court once per generated hall. */
    private void spawnFallenSubjectsIfNeeded(ServerLevel level, BlockPos origin, BlockState controllerState) {
        if (fallenSubjectsSpawned || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }

        Direction facing = arenaFacing(level, origin, controllerState);
        Direction right = facing.getClockWise();
        boolean allReady = true;
        for (int[] guard : FALLEN_SUBJECT_SPAWNS) {
            BlockPos spawnPos = origin
                    .relative(right, guard[0])
                    .relative(facing, guard[1])
                    .above();
            if (!level.hasChunkAt(spawnPos)) {
                allReady = false;
                continue;
            }

            AABB guardPost = new AABB(spawnPos).inflate(1.5, 1.0, 1.5);
            boolean alreadyPresent = !level.getEntitiesOfClass(
                    FallenSubject.class,
                    guardPost,
                    FallenSubject::isAlive
            ).isEmpty();
            if (alreadyPresent) {
                continue;
            }

            FallenSubject subject = ModEntities.FALLEN_SUBJECT.get().create(level, EntitySpawnReason.EVENT);
            if (subject == null) {
                allReady = false;
                continue;
            }
            subject.snapTo(spawnPos, facing.toYRot(), 0.0F);
            if (!level.noCollision(subject)) {
                subject.discard();
                allReady = false;
                continue;
            }
            subject.equipGuardLoadout(level, switch (guard[2]) {
                case 1 -> TrimPatterns.RIB;
                case 2 -> TrimPatterns.WARD;
                case 3 -> TrimPatterns.SILENCE;
                default -> TrimPatterns.SENTRY;
            });
            subject.setHealth(subject.getMaxHealth());
            if (!level.addFreshEntity(subject)) {
                allReady = false;
            }
        }

        if (allReady) {
            fallenSubjectsSpawned = true;
            setChanged();
        }
    }

    /**
     * Save migration for the original seven-guard prototype. It keeps the five
     * guards nearest the new posts and removes netherite's hidden armor stats
     * from already saved equipment while preserving its visual trim layers.
     */
    private void migrateFallenSubjectRoster(ServerLevel level, BlockPos origin, BlockState controllerState) {
        if (fallenSubjectRosterVersion >= CURRENT_FALLEN_SUBJECT_ROSTER_VERSION) {
            return;
        }

        Direction facing = arenaFacing(level, origin, controllerState);
        Direction right = facing.getClockWise();
        BlockPos cornerA = origin.relative(right, -7).relative(facing, -52).above();
        BlockPos cornerB = origin.relative(right, 7).relative(facing, -24).above(10);
        AABB firstTwoRooms = new AABB(
                Math.min(cornerA.getX(), cornerB.getX()),
                Math.min(cornerA.getY(), cornerB.getY()),
                Math.min(cornerA.getZ(), cornerB.getZ()),
                Math.max(cornerA.getX(), cornerB.getX()) + 1.0,
                Math.max(cornerA.getY(), cornerB.getY()) + 1.0,
                Math.max(cornerA.getZ(), cornerB.getZ()) + 1.0
        );
        int minChunkX = SectionPos.blockToSectionCoord((int) Math.floor(firstTwoRooms.minX));
        int maxChunkX = SectionPos.blockToSectionCoord((int) Math.floor(firstTwoRooms.maxX));
        int minChunkZ = SectionPos.blockToSectionCoord((int) Math.floor(firstTwoRooms.minZ));
        int maxChunkZ = SectionPos.blockToSectionCoord((int) Math.floor(firstTwoRooms.maxZ));
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!level.hasChunkAt(new BlockPos(chunkX << 4, origin.getY(), chunkZ << 4))) {
                    return;
                }
            }
        }
        List<FallenSubject> subjects = level.getEntitiesOfClass(
                FallenSubject.class,
                firstTwoRooms,
                FallenSubject::isAlive
        );
        subjects.sort(Comparator.comparingDouble(subject -> nearestGuardPostDistanceSqr(
                subject,
                origin,
                facing,
                right
        )));
        if (subjects.size() > FALLEN_SUBJECT_SPAWNS.length) {
            subjects.subList(FALLEN_SUBJECT_SPAWNS.length, subjects.size()).forEach(FallenSubject::discard);
            subjects = subjects.subList(0, FALLEN_SUBJECT_SPAWNS.length);
        }

        for (FallenSubject subject : subjects) {
            var armor = subject.getAttribute(Attributes.ARMOR);
            if (armor != null) {
                armor.setBaseValue(18.0);
            }
            for (EquipmentSlot slot : new EquipmentSlot[]{
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            }) {
                var armorStack = subject.getItemBySlot(slot);
                if (!armorStack.isEmpty()) {
                    armorStack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
                }
            }
        }

        fallenSubjectRosterVersion = CURRENT_FALLEN_SUBJECT_ROSTER_VERSION;
        setChanged();
    }

    private static double nearestGuardPostDistanceSqr(
            FallenSubject subject,
            BlockPos origin,
            Direction facing,
            Direction right
    ) {
        double nearest = Double.MAX_VALUE;
        for (int[] guard : FALLEN_SUBJECT_SPAWNS) {
            BlockPos post = origin.relative(right, guard[0]).relative(facing, guard[1]).above();
            nearest = Math.min(
                    nearest,
                    subject.distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5)
            );
        }
        return nearest;
    }

    /** One-time save migration for bosses created at the old wool-level Y coordinate. */
    private void correctLegacyBossSpawnHeight(ServerLevel level, BlockPos origin, BlockState controllerState) {
        if (!bossSpawned || bossSpawnHeightCorrected) {
            return;
        }

        Direction facing = arenaFacing(level, origin, controllerState);
        BlockPos spawnPos = origin.relative(facing, 4).above(2);
        List<FallenKingBoss> bosses = level.getEntitiesOfClass(
                FallenKingBoss.class,
                new AABB(spawnPos).inflate(10.0, 6.0, 10.0),
                FallenKingBoss::isAlive
        );
        if (bosses.isEmpty()) {
            return;
        }

        FallenKingBoss boss = bosses.get(0);
        boss.setArenaAnchor(origin, facing);
        boss.snapTo(spawnPos, facing.getOpposite().toYRot(), 0.0F);
        bossSpawnHeightCorrected = true;
        setChanged();
    }

    /** Removes hostiles which spawned outside and then wandered into a room. */
    private void purgeOtherHostiles(ServerLevel level, BlockPos origin, BlockState controllerState) {
        Direction facing = arenaFacing(level, origin, controllerState);
        Direction right = facing.getClockWise();
        for (int[] region : HALL_INTERIOR_REGIONS) {
            BlockPos cornerA = origin.relative(right, region[0]).relative(facing, region[2]).above(region[4]);
            BlockPos cornerB = origin.relative(right, region[1]).relative(facing, region[3]).above(region[5]);
            AABB room = new AABB(
                    Math.min(cornerA.getX(), cornerB.getX()),
                    Math.min(cornerA.getY(), cornerB.getY()),
                    Math.min(cornerA.getZ(), cornerB.getZ()),
                    Math.max(cornerA.getX(), cornerB.getX()) + 1.0,
                    Math.max(cornerA.getY(), cornerB.getY()) + 1.0,
                    Math.max(cornerA.getZ(), cornerB.getZ()) + 1.0
            );
            level.getEntitiesOfClass(
                            Monster.class,
                            room,
                            monster -> !(monster instanceof FallenKingBoss) && !(monster instanceof FallenSubject)
                    )
                    .forEach(Monster::discard);
        }
    }

    private void restoreThrough(ServerLevel level, BlockPos origin, BlockState controllerState, int maxForward) {
        Direction facing = arenaFacing(level, origin, controllerState);
        Direction right = facing.getClockWise();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int lateral = -12; lateral <= 12; lateral++) {
            for (int forward = -24; forward <= 8; forward++) {
                if (forward > maxForward) {
                    continue;
                }

                int dx = lateral * right.getStepX() + forward * facing.getStepX();
                int dz = lateral * right.getStepZ() + forward * facing.getStepZ();

                for (int dy = -3; dy <= 13; dy++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState current = level.getBlockState(cursor);
                    BlockState restored = restoredState(current);
                    if (!restored.equals(current)) {
                        restorationSnapshot.putIfAbsent(cursor.subtract(origin), current);
                        level.setBlock(cursor, restored, Block.UPDATE_ALL);
                    }
                }
            }
        }
        setChanged();
    }

    private void returnToRuins(ServerLevel level, BlockPos origin) {
        if (restorationSnapshot.isEmpty()) {
            return;
        }

        int returnedBlocks = 0;
        for (Map.Entry<BlockPos, BlockState> entry : restorationSnapshot.entrySet()) {
            BlockPos target = origin.offset(entry.getKey());
            BlockState original = entry.getValue();
            BlockState current = level.getBlockState(target);
            // Do not overwrite an unrelated block a player may have changed during
            // the short vision. Only undo the exact pristine state made by us.
            if (current.equals(restoredState(original))) {
                level.setBlock(target, original, Block.UPDATE_ALL);
                returnedBlocks++;
            }
        }
        restorationSnapshot.clear();
        setChanged();

        // The vision does not simply switch off: it collapses into a bass-heavy
        // void surge, followed by two accelerating heartbeats before the throne
        // receives the final boss-focus sound.
        level.playSound(null, origin, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.05F, 0.52F);
        playDreadPulse(level, origin, 0.78F, 1.0F);
        level.sendParticles(
                ParticleTypes.LARGE_SMOKE,
                origin.getX() + 0.5,
                origin.getY() + 5.0,
                origin.getZ() + 0.5,
                Math.min(180, Math.max(40, returnedBlocks / 5)),
                9.0,
                4.0,
                12.0,
                0.015
        );
    }

    /**
     * Biome decoration runs after structures and can therefore put mushrooms or
     * ground-cover blocks on top of an otherwise sealed hall. Once all chunks of
     * the three-room footprint are loaded, remove only natural decoration and
     * terrain intrusions; authored vines and cobwebs deliberately remain.
     */
    private void sanitizeNaturalGrowth(ServerLevel level, BlockPos origin, BlockState controllerState) {
        if (naturalGrowthSanitized) {
            return;
        }

        Direction facing = arenaFacing(level, origin, controllerState);
        Direction right = facing.getClockWise();
        BlockPos cornerA = origin.relative(facing, -52).relative(right, -10).above();
        BlockPos cornerB = origin.relative(facing, 7).relative(right, 10).above(13);
        int minX = Math.min(cornerA.getX(), cornerB.getX());
        int maxX = Math.max(cornerA.getX(), cornerB.getX());
        int minZ = Math.min(cornerA.getZ(), cornerB.getZ());
        int maxZ = Math.max(cornerA.getZ(), cornerB.getZ());

        for (int chunkX = Math.floorDiv(minX, 16); chunkX <= Math.floorDiv(maxX, 16); chunkX++) {
            for (int chunkZ = Math.floorDiv(minZ, 16); chunkZ <= Math.floorDiv(maxZ, 16); chunkZ++) {
                if (!level.hasChunk(chunkX, chunkZ)) {
                    return;
                }
            }
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int removed = 0;
        for (int[] region : HALL_INTERIOR_REGIONS) {
            for (int lateral = region[0]; lateral <= region[1]; lateral++) {
                for (int forward = region[2]; forward <= region[3]; forward++) {
                    int dx = lateral * right.getStepX() + forward * facing.getStepX();
                    int dz = lateral * right.getStepZ() + forward * facing.getStepZ();
                    for (int dy = region[4]; dy <= region[5]; dy++) {
                        cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                        BlockState current = level.getBlockState(cursor);
                        if (isUnwantedNaturalGrowth(current)) {
                            level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                            removed++;
                        }
                    }
                }
            }
        }

        naturalGrowthSanitized = true;
        setChanged();
        if (removed > 0) {
            com.wardanger.relicsofthefallen.RelicsOfTheFallen.LOGGER.debug(
                    "Removed {} biome-decoration blocks from a Fallen King Hall at {}",
                    removed,
                    origin
            );
        }
    }

    private static boolean isUnwantedNaturalGrowth(BlockState state) {
        return state.is(Blocks.BROWN_MUSHROOM)
                || state.is(Blocks.RED_MUSHROOM)
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.SNOW)
                || state.is(Blocks.MOSS_CARPET)
                || state.is(Blocks.AZALEA)
                || state.is(Blocks.FLOWERING_AZALEA)
                || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.SAPLINGS)
                || state.is(BlockTags.LOGS)
                || state.is(BlockTags.LEAVES);
    }

    /** Backfills the standards into halls generated before the banner update. */
    private void migrateRoyalBanners(ServerLevel level, BlockPos origin, BlockState controllerState) {
        if (royalBannerVersion >= CURRENT_ROYAL_BANNER_VERSION) {
            return;
        }

        Direction facing = arenaFacing(level, origin, controllerState);
        Direction right = facing.getClockWise();
        for (int[] banner : ROYAL_BANNER_POSITIONS) {
            BlockPos bannerPos = origin
                    .relative(right, banner[0])
                    .relative(facing, banner[1])
                    .above(banner[2]);
            if (!level.hasChunkAt(bannerPos)) {
                return;
            }
        }

        for (int[] banner : ROYAL_BANNER_POSITIONS) {
            BlockPos bannerPos = origin
                    .relative(right, banner[0])
                    .relative(facing, banner[1])
                    .above(banner[2]);
            BlockState current = level.getBlockState(bannerPos);
            if (current.isAir()
                    || current.is(Blocks.ORANGE_WALL_BANNER)
                    || current.is(Blocks.ORANGE_BANNER)) {
                Direction bannerFacing = banner[1] == 6
                        ? facing.getOpposite()
                        : banner[0] > 0 ? right.getOpposite() : right;
                level.setBlock(
                        bannerPos,
                        ModBlocks.FALLEN_KING_BANNER_RUINED.get().defaultBlockState()
                                .setValue(RoyalWallBannerBlock.FACING, bannerFacing),
                        Block.UPDATE_ALL
                );
            }
        }

        royalBannerVersion = CURRENT_ROYAL_BANNER_VERSION;
        setChanged();
    }

    /** Keeps the authored flames lit and backfills ritual dust in older halls. */
    private void maintainRitualDetails(ServerLevel level, BlockPos origin, BlockState controllerState) {
        Direction facing = arenaFacing(level, origin, controllerState);
        Direction right = facing.getClockWise();
        boolean pristineFlames = phase == Phase.RESTORING && introTicks >= 130 && introTicks < 230;
        BlockState wantedBase = pristineFlames
                ? Blocks.NETHERRACK.defaultBlockState()
                : Blocks.SOUL_SOIL.defaultBlockState();
        BlockState wantedFlame = pristineFlames
                ? Blocks.FIRE.defaultBlockState()
                : Blocks.SOUL_FIRE.defaultBlockState();

        for (int lateral : new int[]{-5, 5}) {
            BlockPos flamePos = origin.relative(facing, 5).relative(right, lateral).above(4);
            BlockPos basePos = flamePos.below();
            if (!level.hasChunkAt(flamePos)) {
                continue;
            }
            BlockState base = level.getBlockState(basePos);
            if (!base.is(wantedBase.getBlock())
                    && (base.isAir() || base.is(Blocks.SOUL_SOIL) || base.is(Blocks.NETHERRACK))) {
                level.setBlock(basePos, wantedBase, Block.UPDATE_ALL);
            }
            BlockState flame = level.getBlockState(flamePos);
            if (!flame.is(wantedFlame.getBlock())
                    && (flame.isAir() || flame.is(Blocks.SOUL_FIRE) || flame.is(Blocks.FIRE))) {
                level.setBlock(flamePos, wantedFlame, Block.UPDATE_ALL);
            }
        }

        if (phase != Phase.RESTORING) {
            for (int[] dust : RITUAL_DUST) {
                BlockPos dustPos = origin.relative(right, dust[0]).relative(facing, dust[1]).above();
                if (!level.hasChunkAt(dustPos)) {
                    continue;
                }
                BlockState current = level.getBlockState(dustPos);
                if (current.isAir()) {
                    level.setBlock(dustPos, Blocks.REDSTONE_WIRE.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    private static BlockState restoredState(BlockState state) {
        if (state.is(ModBlocks.FALLEN_KING_BANNER_RUINED.get())) {
            return copySharedProperties(
                    state,
                    ModBlocks.FALLEN_KING_BANNER_PRISTINE.get().defaultBlockState()
            );
        }
        if (state.is(Blocks.CRACKED_STONE_BRICKS) || state.is(Blocks.MOSSY_STONE_BRICKS)) {
            return Blocks.STONE_BRICKS.defaultBlockState();
        }
        if (state.is(Blocks.CRACKED_DEEPSLATE_BRICKS)) {
            return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        }
        if (state.is(Blocks.CRACKED_DEEPSLATE_TILES)) {
            return Blocks.DEEPSLATE_TILES.defaultBlockState();
        }
        if (state.is(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)) {
            return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        if (state.is(Blocks.MOSSY_STONE_BRICK_STAIRS)) {
            return copySharedProperties(state, Blocks.STONE_BRICK_STAIRS.defaultBlockState());
        }
        if (state.is(Blocks.MOSSY_STONE_BRICK_SLAB)) {
            return copySharedProperties(state, Blocks.STONE_BRICK_SLAB.defaultBlockState());
        }
        if (state.is(Blocks.MOSSY_STONE_BRICK_WALL)) {
            return copySharedProperties(state, Blocks.STONE_BRICK_WALL.defaultBlockState());
        }
        if (state.is(Blocks.MOSSY_COBBLESTONE)) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        if (state.is(Blocks.TUFF_WALL)) {
            return Blocks.POLISHED_TUFF.defaultBlockState();
        }
        if (state.is(Blocks.SOUL_LANTERN)) {
            return copySharedProperties(state, Blocks.LANTERN.defaultBlockState());
        }
        if (state.is(Blocks.SOUL_SOIL)) {
            // Normal fire would turn back into soul fire on its next scheduled
            // tick if the soul-soil base stayed in place during the vision.
            return Blocks.NETHERRACK.defaultBlockState();
        }
        if (state.is(Blocks.SOUL_FIRE)) {
            return Blocks.FIRE.defaultBlockState();
        }
        if (state.is(Blocks.COBWEB)
                || state.is(Blocks.VINE)
                || state.is(Blocks.REDSTONE_WIRE)
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    private static BlockState copySharedProperties(BlockState source, BlockState target) {
        for (Property<?> property : source.getProperties()) {
            if (target.hasProperty(property)) {
                target = copyProperty(source, target, property);
            }
        }
        return target;
    }

    private static <T extends Comparable<T>> BlockState copyProperty(
            BlockState source,
            BlockState target,
            Property<T> property
    ) {
        return target.setValue(property, source.getValue(property));
    }

    private static List<ServerPlayer> playersInArena(ServerLevel level, BlockPos pos, BlockState state) {
        Direction facing = arenaFacing(level, pos, state);
        Direction right = facing.getClockWise();
        int minX = Math.min(
                -24 * facing.getStepX() - 13 * right.getStepX(),
                9 * facing.getStepX() + 13 * right.getStepX()
        );
        int maxX = Math.max(
                -24 * facing.getStepX() - 13 * right.getStepX(),
                9 * facing.getStepX() + 13 * right.getStepX()
        );
        int minZ = Math.min(
                -24 * facing.getStepZ() - 13 * right.getStepZ(),
                9 * facing.getStepZ() + 13 * right.getStepZ()
        );
        int maxZ = Math.max(
                -24 * facing.getStepZ() - 13 * right.getStepZ(),
                9 * facing.getStepZ() + 13 * right.getStepZ()
        );
        AABB detectionBox = new AABB(minX, -3.0, minZ, maxX + 1.0, 14.0, maxZ + 1.0).move(pos);
        return level.getEntitiesOfClass(
                ServerPlayer.class,
                detectionBox,
                player -> player.isAlive() && !player.isSpectator()
        );
    }

    /**
     * Finds the throne's gold upholstery marker so already generated, rotated halls
     * also aim their restoration sweep and finale correctly. New placements rotate
     * the controller state as well, but the marker lookup keeps old saves compatible.
     */
    private static Direction arenaFacing(ServerLevel level, BlockPos origin, BlockState controllerState) {
        for (Direction direction : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            BlockPos throneMarker = origin.relative(direction, 7).above(6);
            if (level.getBlockState(throneMarker).is(Blocks.GOLD_BLOCK)) {
                return direction;
            }
        }
        return controllerState.getValue(ArenaControllerBlock.FACING);
    }

    private static void showMessage(List<ServerPlayer> players, String translationKey, boolean actionBar) {
        Component message = Component.translatable(translationKey);
        for (ServerPlayer player : players) {
            player.sendSystemMessage(message, actionBar);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("phase", phase.getSerializedName());
        output.putInt("intro_ticks", introTicks);
        output.putBoolean("natural_growth_sanitized", naturalGrowthSanitized);
        output.putBoolean("boss_spawned", bossSpawned);
        output.putBoolean("boss_spawn_height_corrected", bossSpawnHeightCorrected);
        output.putBoolean("fallen_subjects_spawned", fallenSubjectsSpawned);
        output.putInt("fallen_subject_roster_version", fallenSubjectRosterVersion);
        output.putInt("royal_banner_version", royalBannerVersion);
        if (!restorationSnapshot.isEmpty()) {
            output.store(
                    "restoration_snapshot",
                    TemporarilyRestoredBlock.CODEC.listOf(),
                    restorationSnapshot.entrySet().stream()
                            .map(entry -> new TemporarilyRestoredBlock(entry.getKey(), entry.getValue()))
                            .toList()
            );
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        phase = Phase.CODEC.byName(input.getStringOr("phase", Phase.DORMANT.getSerializedName()), Phase.DORMANT);
        introTicks = input.getIntOr("intro_ticks", 0);
        naturalGrowthSanitized = input.getBooleanOr("natural_growth_sanitized", false);
        bossSpawned = input.getBooleanOr("boss_spawned", false);
        bossSpawnHeightCorrected = input.getBooleanOr("boss_spawn_height_corrected", false);
        fallenSubjectsSpawned = input.getBooleanOr("fallen_subjects_spawned", false);
        fallenSubjectRosterVersion = input.getIntOr("fallen_subject_roster_version", 0);
        royalBannerVersion = input.getIntOr("royal_banner_version", 0);
        restorationSnapshot.clear();
        input.read("restoration_snapshot", TemporarilyRestoredBlock.CODEC.listOf())
                .orElse(List.of())
                .forEach(entry -> restorationSnapshot.put(entry.offset(), entry.originalState()));
    }

    private record TemporarilyRestoredBlock(BlockPos offset, BlockState originalState) {
        private static final Codec<TemporarilyRestoredBlock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("offset").forGetter(TemporarilyRestoredBlock::offset),
                BlockState.CODEC.fieldOf("state").forGetter(TemporarilyRestoredBlock::originalState)
        ).apply(instance, TemporarilyRestoredBlock::new));
    }

    private enum Phase implements StringRepresentable {
        DORMANT("dormant"),
        RESTORING("restoring"),
        AWAITING_BOSS("awaiting_boss"),
        BOSS_ACTIVE("boss_active");

        private static final StringRepresentable.EnumCodec<Phase> CODEC = StringRepresentable.fromEnum(Phase::values);
        private final String name;

        Phase(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
