package com.wardanger.relicsofthefallen.gametest;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.arena.ArenaControllerBlock;
import com.wardanger.relicsofthefallen.content.boss.FallenKingBoss;
import com.wardanger.relicsofthefallen.content.boss.FallenKingAnimation;
import com.wardanger.relicsofthefallen.content.boss.FallenSubject;
import com.wardanger.relicsofthefallen.content.boss.HallMobRules;
import com.wardanger.relicsofthefallen.content.decor.RoyalWallBannerBlock;
import com.wardanger.relicsofthefallen.registry.ModBlocks;
import com.wardanger.relicsofthefallen.registry.ModEntities;
import com.wardanger.relicsofthefallen.registry.ModItems;
import com.wardanger.relicsofthefallen.worldgen.DryLandJigsawStructure;
import com.wardanger.relicsofthefallen.worldgen.MultiExclusionRandomSpreadStructurePlacement;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Development-only structural smoke test executed by runGameTestServer. */
public final class StructureGameTestValidator {
    private static final ResourceKey<Structure> FALLEN_KING_HALL = ResourceKey.create(
            Registries.STRUCTURE,
            RelicsOfTheFallen.id("fallen_king_hall")
    );
    private static final ResourceKey<StructureSet> FALLEN_KING_HALLS = ResourceKey.create(
            Registries.STRUCTURE_SET,
            RelicsOfTheFallen.id("fallen_king_halls")
    );
    private static final ResourceKey<StructureSet> VILLAGES = ResourceKey.create(
            Registries.STRUCTURE_SET,
            net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", "villages")
    );

    private StructureGameTestValidator() {
    }

    public static void validate(ServerStartedEvent event) {
        if (!(event.getServer() instanceof GameTestServer)) {
            return;
        }

        StructureTemplate entrance = loadTemplate(event, "entrance");
        StructureTemplate antechamber = loadTemplate(event, "antechamber");
        StructureTemplate bossRoom = loadTemplate(event, "boss_room");

        validateBossFoundation(event);

        requireSize(entrance, "entrance", 15, 14, 17);
        requireSize(antechamber, "antechamber", 17, 14, 17);
        requireSize(bossRoom, "boss_room", 25, 17, 31);

        requireConnector(entrance, "relicsofthefallen:entrance_exit", "relicsofthefallen:antechamber");
        requireConnector(antechamber, "relicsofthefallen:antechamber", "minecraft:empty");
        requireConnector(antechamber, "relicsofthefallen:antechamber_exit", "relicsofthefallen:boss_room");
        requireConnector(bossRoom, "relicsofthefallen:boss_room", "minecraft:empty");
        if (!entrance.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.IRON_BARS, false).isEmpty()) {
            throw new IllegalStateException("Fallen King Hall entrance facade must not contain iron bars");
        }
        var entranceStoneStairs = entrance.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.STONE_BRICK_STAIRS, false);
        var entranceMossyStairs = entrance.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.MOSSY_STONE_BRICK_STAIRS, false);
        int entranceStairs = entranceStoneStairs.size() + entranceMossyStairs.size();
        if (entranceStairs != 21) {
            throw new IllegalStateException("Fallen King Hall entrance must contain three complete seven-block stair rows");
        }
        if (java.util.stream.Stream.concat(entranceStoneStairs.stream(), entranceMossyStairs.stream())
                .anyMatch(info -> info.state().getValue(BlockStateProperties.HORIZONTAL_FACING) != Direction.SOUTH)) {
            throw new IllegalStateException("Fallen King Hall entrance stairs must rise south toward the doorway");
        }
        if (antechamber.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.SPRUCE_FENCE, false).size() != 12) {
            throw new IllegalStateException("Fallen King Hall antechamber must contain four complete spruce-fence lantern brackets");
        }
        var antechamberLanterns = antechamber.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                Blocks.SOUL_LANTERN,
                false
        );
        if (antechamberLanterns.size() != 4
                || antechamberLanterns.stream().anyMatch(info -> !info.state().getValue(LanternBlock.HANGING))
                || !antechamber.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.IRON_CHAIN, false).isEmpty()) {
            throw new IllegalStateException("Fallen King Hall antechamber must use only its four pillar-mounted hanging lanterns");
        }
        var antechamberRoofSlabs = antechamber.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                Blocks.STONE_BRICK_SLAB,
                false
        );
        if (antechamberRoofSlabs.stream().noneMatch(info -> info.pos().equals(new BlockPos(5, 13, 5)))
                || antechamberRoofSlabs.stream().noneMatch(info -> info.pos().equals(new BlockPos(11, 13, 11)))) {
            throw new IllegalStateException("Fallen King Hall antechamber roof cap must be completely sealed");
        }
        var entranceBrazierTrapdoors = entrance.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                Blocks.SPRUCE_TRAPDOOR,
                false
        );
        if (entranceBrazierTrapdoors.size() != 6
                || entranceBrazierTrapdoors.stream().anyMatch(info -> !info.state().getValue(TrapDoorBlock.OPEN))
                || entrance.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.SOUL_FIRE, false).size() != 2) {
            throw new IllegalStateException("Fallen King Hall entrance must contain two symmetric three-sided soul braziers");
        }
        requireSolidEntranceBrazierBacks(entrance);
        requireStoneBrickEntranceBrazierCaps(entrance);
        requireChiseledArchSides(entrance, "entrance front", 7, 3);
        requireChiseledArchSides(entrance, "entrance rear", 7, 16);
        requireChiseledArchSides(antechamber, "antechamber front", 8, 0);
        requireChiseledArchSides(antechamber, "antechamber rear", 8, 16);
        requireChiseledArchSides(bossRoom, "boss-room entrance", 12, 0);
        requireWeatheredFoundationVeneer(entrance, "entrance", 1, 13, 3, 16);
        requireWeatheredFoundationVeneer(antechamber, "antechamber", 0, 16, 0, 16);
        requireWeatheredFoundationVeneer(bossRoom, "boss room", 1, 23, 0, 30);
        requireWeatheringRatio(entrance, "entrance");
        requireWeatheringRatio(antechamber, "antechamber");
        requireWeatheringRatio(bossRoom, "boss_room");
        requireWeatheredRegion(
                bossRoom,
                "boss-room side walls",
                pos -> (pos.getX() == 1 || pos.getX() == 23)
                        && pos.getY() >= 4 && pos.getY() <= 12
                        && pos.getZ() >= 1 && pos.getZ() <= 29
        );
        requireWeatheredRegion(
                bossRoom,
                "boss-room end walls",
                pos -> (pos.getZ() == 0 || pos.getZ() == 30)
                        && pos.getY() >= 4 && pos.getY() <= 14
                        && pos.getX() >= 1 && pos.getX() <= 23
        );
        requireWeatheredRegion(
                bossRoom,
                "boss-room aisle roofs",
                pos -> pos.getY() == 13
                        && ((pos.getX() >= 1 && pos.getX() <= 6)
                        || (pos.getX() >= 18 && pos.getX() <= 23))
        );
        requireMossySlabRatio(bossRoom, "boss-room upper roof");
        if (bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), ModBlocks.ARENA_CONTROLLER.get(), false).size() != 1) {
            throw new IllegalStateException("Fallen King Hall boss room must contain exactly one arena controller");
        }
        if (ModBlocks.ARENA_CONTROLLER.get().defaultBlockState().rotate(Rotation.CLOCKWISE_90)
                .getValue(ArenaControllerBlock.FACING) != Direction.WEST) {
            throw new IllegalStateException("Fallen King Hall arena controller facing must rotate with jigsaw placement");
        }
        var ruinedBanners = bossRoom.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                ModBlocks.FALLEN_KING_BANNER_RUINED.get(),
                false
        );
        if (ruinedBanners.size() != 6
                || !bossRoom.filterBlocks(
                        BlockPos.ZERO,
                        new StructurePlaceSettings(),
                        ModBlocks.FALLEN_KING_BANNER_PRISTINE.get(),
                        false
                ).isEmpty()
                || ruinedBanners.stream().anyMatch(info ->
                        info.state().getValue(RoyalWallBannerBlock.FACING).getAxis().isVertical())) {
            throw new IllegalStateException("Fallen King Hall must begin with six horizontally mounted ruined royal banners");
        }
        var braziers = bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.SPRUCE_TRAPDOOR, false);
        if (braziers.size() != 8 || braziers.stream().anyMatch(info -> !info.state().getValue(TrapDoorBlock.OPEN))) {
            throw new IllegalStateException("Fallen King Hall braziers must contain eight open spruce trapdoors");
        }
        if (bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.SOUL_SOIL, false).size() != 2
                || bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.SOUL_FIRE, false).size() != 2) {
            throw new IllegalStateException("Fallen King Hall throne braziers must start with two supported soul flames");
        }
        var clerestoryBars = bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.IRON_BARS, false);
        if (clerestoryBars.size() != 36 || clerestoryBars.stream().anyMatch(info ->
                !info.state().getValue(CrossCollisionBlock.NORTH)
                        || !info.state().getValue(CrossCollisionBlock.SOUTH)
                        || info.state().getValue(CrossCollisionBlock.EAST)
                        || info.state().getValue(CrossCollisionBlock.WEST))) {
            throw new IllegalStateException("Fallen King Hall clerestory must contain three connected iron-bar windows per side");
        }
        if (!bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.STONE_BRICK_STAIRS, false).isEmpty()) {
            throw new IllegalStateException("Fallen King Hall boss room must not contain stray stone-brick stairs");
        }
        var yellowWool = bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.YELLOW_WOOL, false);
        long throneStrip = yellowWool.stream().filter(info ->
                info.pos().getY() == 4
                        && info.pos().getZ() == 26
                        && info.pos().getX() >= 9
                        && info.pos().getX() <= 15
        ).count();
        if (yellowWool.size() != 9 || throneStrip != 7) {
            throw new IllegalStateException("Fallen King Hall must keep exactly seven yellow wool blocks in one strip before the throne");
        }
        if (bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.SPRUCE_FENCE, false).size() != 18) {
            throw new IllegalStateException("Fallen King Hall boss room must contain six complete spruce-fence lantern brackets");
        }
        if (bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.TUFF_WALL, false).size() != 20) {
            throw new IllegalStateException("Fallen King Hall boss room columns are missing their varied tuff-wall shaft details");
        }
        var ritualDust = bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.REDSTONE_WIRE, false);
        long throneDust = ritualDust.stream().filter(info -> info.pos().getZ() >= 26).count();
        if (ritualDust.size() != 11
                || throneDust < 4
                || ritualDust.stream().anyMatch(info -> info.pos().getY() != FLOOR_DECORATION_Y)) {
            throw new IllegalStateException("Fallen King Hall boss room must contain eleven floor-level ritual dust traces, including four around the throne");
        }
        var entranceCobwebs = entrance.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.COBWEB, false);
        var antechamberCobwebs = antechamber.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.COBWEB, false);
        var cobwebs = bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.COBWEB, false);
        if (entranceCobwebs.size() < 6 || entranceCobwebs.size() > 8
                || entranceCobwebs.stream().anyMatch(info -> info.pos().getY() < 9)
                || antechamberCobwebs.size() < 6 || antechamberCobwebs.size() > 8
                || antechamberCobwebs.stream().anyMatch(info -> info.pos().getY() < 10)
                || cobwebs.size() < 10 || cobwebs.size() > 12
                || cobwebs.stream().anyMatch(info -> info.pos().getY() < 11)
                || cobwebs.stream().filter(info -> info.pos().getY() == 11).count() < 2
                || cobwebs.stream().filter(info -> info.pos().getY() == 14).count() < 2) {
            throw new IllegalStateException("Fallen King Hall cobwebs must be scattered across ceilings and upper column edges");
        }
        var roofBricks = bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.TUFF_BRICKS, false);
        var roofSlabs = bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.STONE_BRICK_SLAB, false);
        var mossyRoofSlabs = bossRoom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.MOSSY_STONE_BRICK_SLAB, false);
        if (roofBricks.stream().noneMatch(info -> info.pos().equals(new BlockPos(8, 15, 18)))
                || roofBricks.stream().noneMatch(info -> info.pos().equals(new BlockPos(9, 15, 18)))
                || java.util.stream.Stream.concat(roofSlabs.stream(), mossyRoofSlabs.stream())
                .noneMatch(info -> info.pos().equals(new BlockPos(8, 16, 18)))) {
            throw new IllegalStateException("Fallen King Hall boss-room roof must be sealed above the central nave");
        }

        Registry<Structure> structures = event.getServer().registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Structure hall = structures.getValueOrThrow(FALLEN_KING_HALL);
        if (!(hall instanceof DryLandJigsawStructure)) {
            throw new IllegalStateException("Fallen King Hall must use the dry-land jigsaw structure type");
        }

        StructureSet hallSet = event.getServer().registryAccess()
                .lookupOrThrow(Registries.STRUCTURE_SET)
                .getValueOrThrow(FALLEN_KING_HALLS);
        if (!(hallSet.placement() instanceof MultiExclusionRandomSpreadStructurePlacement placement)
                || placement.spacing() != 24
                || placement.separation() != 8
                || placement.exclusionZones().size() != 5
                || placement.exclusionZones().stream().noneMatch(zone -> zone.chunkCount() == 10
                        && zone.otherSet().is(VILLAGES))) {
            throw new IllegalStateException("Fallen King Hall must use 24/8 multi-exclusion placement with a ten-chunk village buffer");
        }

        Registry<StructureTemplatePool> pools = event.getServer().registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
        for (String poolName : new String[]{"entrance", "antechamber", "boss_room"}) {
            ResourceKey<StructureTemplatePool> poolKey = ResourceKey.create(
                    Registries.TEMPLATE_POOL,
                    RelicsOfTheFallen.id("fallen_king_hall/" + poolName)
            );
            if (pools.getValueOrThrow(poolKey).size() != 1) {
                throw new IllegalStateException("Fallen King Hall pool must contain exactly one greybox element: " + poolName);
            }
        }

        RelicsOfTheFallen.LOGGER.info(
                "Validated Fallen King Hall: boss Monster foundation and golem immunity, multi-structure exclusion, 30%+ weathering, cinematic ritual traces, ceiling webs in all rooms, seven-block throne strip, 3 templates, and the complete connector chain"
        );
    }

    private static void validateBossFoundation(ServerStartedEvent event) {
        if (ModEntities.FALLEN_KING.get().getCategory() != MobCategory.MONSTER) {
            throw new IllegalStateException("The Fallen King must be registered in the hostile mob category");
        }

        var level = event.getServer().overworld();
        FallenKingBoss boss = ModEntities.FALLEN_KING.get().create(level, EntitySpawnReason.EVENT);
        FallenSubject subject = ModEntities.FALLEN_SUBJECT.get().create(level, EntitySpawnReason.EVENT);
        var golem = EntityType.IRON_GOLEM.create(level, EntitySpawnReason.EVENT);
        if (boss == null || subject == null || golem == null || !(boss instanceof Monster)) {
            throw new IllegalStateException("The Fallen King, subjects, and iron-golem combat test entities must be constructible");
        }
        if (boss.getMaxHealth() != 200.0F || boss.canAttack(golem)) {
            throw new IllegalStateException("The Fallen King must have boss health and may only target players");
        }
        if (!boss.getMainHandItem().is(ModItems.EXCALIBUR.get())
                || boss.getMainHandItem().getMaxDamage() < 2000
                || boss.getMainArm() != HumanoidArm.RIGHT) {
            throw new IllegalStateException("The Fallen King must wield the durable Excalibur item in his right hand");
        }
        boss.setCombatAnimation(FallenKingAnimation.DASH_WINDUP, 4);
        if (boss.getCombatAnimation() != FallenKingAnimation.DASH_WINDUP
                || boss.getCombatAnimationTick(0.0F) != 4.0F
                || FallenKingAnimation.byId(FallenKingAnimation.SLAM.id()) != FallenKingAnimation.SLAM
                || FallenKingAnimation.byId(FallenKingAnimation.CRESCENT_SLASH.id()) != FallenKingAnimation.CRESCENT_SLASH
                || FallenKingAnimation.byId(FallenKingAnimation.GROUND_STAB.id()) != FallenKingAnimation.GROUND_STAB) {
            throw new IllegalStateException("Fallen King combat animation state must synchronize by stable IDs");
        }
        boss.setCombatAnimation(FallenKingAnimation.NONE, 0);

        subject.equipGuardLoadout(level, TrimPatterns.SENTRY);
        if (ModEntities.FALLEN_SUBJECT.get().getCategory() != MobCategory.MONSTER
                || subject.getMaxHealth() != 30.0F
                || subject.getAttributeValue(Attributes.ARMOR) != 18.0
                || subject.canAttack(golem)) {
            throw new IllegalStateException("Fallen Subjects must be balanced persistent player-only guards");
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        }) {
            var trim = subject.getItemBySlot(slot).get(DataComponents.TRIM);
            var modifiers = subject.getItemBySlot(slot).getOrDefault(
                    DataComponents.ATTRIBUTE_MODIFIERS,
                    ItemAttributeModifiers.EMPTY
            );
            if (trim == null || !trim.material().is(TrimMaterials.GOLD) || !modifiers.modifiers().isEmpty()) {
                throw new IllegalStateException("Fallen Subject armor must look gold-trimmed without netherite combat stats");
            }
        }

        LivingChangeTargetEvent targetEvent = new LivingChangeTargetEvent(
                golem,
                boss,
                LivingChangeTargetEvent.LivingTargetType.MOB_TARGET
        );
        HallMobRules.protectBossFromTargeting(targetEvent);
        if (targetEvent.getNewAboutToBeSetTarget() != null) {
            throw new IllegalStateException("Iron golems and ordinary mobs must not retain the Fallen King as a target");
        }
        if (boss.hurtServer(level, level.damageSources().mobAttack(golem), 15.0F)) {
            throw new IllegalStateException("Iron golems must not be able to damage the Fallen King");
        }
        LivingChangeTargetEvent subjectTargetEvent = new LivingChangeTargetEvent(
                golem,
                subject,
                LivingChangeTargetEvent.LivingTargetType.MOB_TARGET
        );
        HallMobRules.protectBossFromTargeting(subjectTargetEvent);
        if (subjectTargetEvent.getNewAboutToBeSetTarget() != null
                || subject.hurtServer(level, level.damageSources().mobAttack(golem), 15.0F)) {
            throw new IllegalStateException("Iron golems must neither target nor damage Fallen Subjects");
        }
    }

    private static final int FLOOR_DECORATION_Y = 4;

    private static StructureTemplate loadTemplate(ServerStartedEvent event, String name) {
        return event.getServer().getStructureManager()
                .get(RelicsOfTheFallen.id("fallen_king_hall/" + name))
                .orElseThrow(() -> new IllegalStateException("Missing Fallen King Hall template: " + name));
    }

    private static void requireSolidEntranceBrazierBacks(StructureTemplate entrance) {
        var stoneBricks = entrance.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                Blocks.STONE_BRICKS,
                false
        );
        var mossyStoneBricks = entrance.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                Blocks.MOSSY_STONE_BRICKS,
                false
        );
        var crackedStoneBricks = entrance.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                Blocks.CRACKED_STONE_BRICKS,
                false
        );
        for (int centerX : new int[]{2, 12}) {
            for (int x = centerX - 1; x <= centerX + 1; x++) {
                for (int y = 0; y <= 3; y++) {
                    BlockPos expected = new BlockPos(x, y, 2);
                    if (stoneBricks.stream().noneMatch(info -> info.pos().equals(expected))
                            && mossyStoneBricks.stream().noneMatch(info -> info.pos().equals(expected))
                            && crackedStoneBricks.stream().noneMatch(info -> info.pos().equals(expected))) {
                        throw new IllegalStateException(
                                "Fallen King Hall entrance brazier backs must be solid at " + expected
                        );
                    }
                }
            }
        }
    }

    private static void requireChiseledArchSides(
            StructureTemplate template,
            String name,
            int centerX,
            int z
    ) {
        var chiseledTuff = template.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                Blocks.CHISELED_TUFF_BRICKS,
                false
        );
        for (int x : new int[]{centerX - 2, centerX + 2}) {
            for (int y = 4; y <= 6; y++) {
                BlockPos expected = new BlockPos(x, y, z);
                if (chiseledTuff.stream().noneMatch(info -> info.pos().equals(expected))) {
                    throw new IllegalStateException(
                            "Fallen King Hall " + name + " arch must reach the floor at " + expected
                    );
                }
            }
        }
    }

    private static void requireStoneBrickEntranceBrazierCaps(StructureTemplate entrance) {
        var stoneBricks = entrance.filterBlocks(
                BlockPos.ZERO,
                new StructurePlaceSettings(),
                Blocks.STONE_BRICKS,
                false
        );
        for (int centerX : new int[]{2, 12}) {
            for (int x = centerX - 1; x <= centerX + 1; x++) {
                BlockPos expected = new BlockPos(x, 3, 1);
                if (stoneBricks.stream().noneMatch(info -> info.pos().equals(expected))) {
                    throw new IllegalStateException(
                            "Fallen King Hall entrance braziers must use clean stone-brick caps at " + expected
                    );
                }
            }
        }
    }

    private static void requireWeatheredFoundationVeneer(
            StructureTemplate template,
            String name,
            int minX,
            int maxX,
            int minZ,
            int maxZ
    ) {
        Predicate<BlockPos> veneer = pos -> pos.getY() >= 0 && pos.getY() <= 3
                && pos.getX() >= minX && pos.getX() <= maxX
                && pos.getZ() >= minZ && pos.getZ() <= maxZ
                && (pos.getX() == minX || pos.getX() == maxX || pos.getZ() == minZ || pos.getZ() == maxZ);
        StructurePlaceSettings settings = new StructurePlaceSettings();
        long clean = template.filterBlocks(BlockPos.ZERO, settings, Blocks.STONE_BRICKS, false)
                .stream().filter(info -> veneer.test(info.pos())).count();
        long mossy = template.filterBlocks(BlockPos.ZERO, settings, Blocks.MOSSY_STONE_BRICKS, false)
                .stream().filter(info -> veneer.test(info.pos())).count();
        long cracked = template.filterBlocks(BlockPos.ZERO, settings, Blocks.CRACKED_STONE_BRICKS, false)
                .stream().filter(info -> veneer.test(info.pos())).count();
        int perimeter = (maxX - minX + 1) * 2 + (maxZ - minZ - 1) * 2;
        int expectedBlocks = perimeter * 4;
        double weatheredRatio = (mossy + cracked) / (double) expectedBlocks;
        if (clean + mossy + cracked != expectedBlocks
                || mossy == 0
                || cracked == 0
                || weatheredRatio < 0.30) {
            throw new IllegalStateException(
                    "Fallen King Hall " + name
                            + " foundation must have a complete one-block stone-brick veneer with mossy and cracked wear"
            );
        }
    }

    private static void requireWeatheringRatio(StructureTemplate template, String name) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        int weathered = template.filterBlocks(BlockPos.ZERO, settings, Blocks.MOSSY_STONE_BRICKS, false).size()
                + template.filterBlocks(BlockPos.ZERO, settings, Blocks.CRACKED_STONE_BRICKS, false).size();
        int clean = template.filterBlocks(BlockPos.ZERO, settings, Blocks.STONE_BRICKS, false).size();
        double ratio = weathered / (double)(weathered + clean);
        if (ratio < 0.30) {
            throw new IllegalStateException(
                    "Fallen King Hall " + name + " weathered brick ratio must be at least 30%, got "
                            + Math.round(ratio * 1000.0) / 10.0 + "%"
            );
        }
    }

    private static void requireWeatheredRegion(
            StructureTemplate template,
            String name,
            Predicate<BlockPos> region
    ) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        long mossy = template.filterBlocks(BlockPos.ZERO, settings, Blocks.MOSSY_STONE_BRICKS, false)
                .stream().filter(info -> region.test(info.pos())).count();
        long cracked = template.filterBlocks(BlockPos.ZERO, settings, Blocks.CRACKED_STONE_BRICKS, false)
                .stream().filter(info -> region.test(info.pos())).count();
        long clean = template.filterBlocks(BlockPos.ZERO, settings, Blocks.STONE_BRICKS, false)
                .stream().filter(info -> region.test(info.pos())).count();
        double ratio = (mossy + cracked) / (double)(mossy + cracked + clean);
        if (mossy == 0 || cracked == 0 || ratio < 0.30) {
            throw new IllegalStateException(
                    "Fallen King Hall " + name + " must visibly mix at least 30% mossy/cracked bricks, got "
                            + Math.round(ratio * 1000.0) / 10.0 + "% (mossy=" + mossy + ", cracked=" + cracked + ")"
            );
        }
    }

    private static void requireMossySlabRatio(StructureTemplate template, String name) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        int mossy = template.filterBlocks(BlockPos.ZERO, settings, Blocks.MOSSY_STONE_BRICK_SLAB, false).size();
        int clean = template.filterBlocks(BlockPos.ZERO, settings, Blocks.STONE_BRICK_SLAB, false).size();
        double ratio = mossy / (double)(mossy + clean);
        if (ratio < 0.30) {
            throw new IllegalStateException(
                    "Fallen King Hall " + name + " must contain at least 30% mossy stone-brick slabs, got "
                            + Math.round(ratio * 1000.0) / 10.0 + "%"
            );
        }
    }

    private static void requireSize(StructureTemplate template, String name, int x, int y, int z) {
        Vec3i actual = template.getSize();
        if (actual.getX() != x || actual.getY() != y || actual.getZ() != z) {
            throw new IllegalStateException(
                    "Unexpected Fallen King Hall template size for " + name + ": " + actual + ", expected " + x + "x" + y + "x" + z
            );
        }
    }

    private static void requireConnector(StructureTemplate template, String name, String target) {
        boolean found = template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW, false)
                .stream()
                .anyMatch(info -> info.nbt() != null
                        && name.equals(info.nbt().getStringOr("name", ""))
                        && target.equals(info.nbt().getStringOr("target", "")));
        if (!found) {
            throw new IllegalStateException("Missing jigsaw connector " + name + " -> " + target);
        }
    }
}
