package com.wardanger.relicsofthefallen.data;

import com.google.common.hash.HashCode;
import com.google.common.hash.Hashing;
import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Produces the editable greybox templates for the first Fallen King Hall.
 *
 * <p>The geometry intentionally lives in code for now: changing room dimensions,
 * palette blocks or connector positions is much less error-prone here than editing
 * thousands of repeated SNBT block entries. The generated .nbt files are ordinary
 * vanilla structure templates and are the only files used by world generation.</p>
 */
public final class FallenKingHallStructureProvider implements DataProvider {
    private static final int FLOOR_Y = 3;

    private static final BlockSpec AIR = BlockSpec.of("minecraft:air");
    private static final BlockSpec STONE_BRICKS = BlockSpec.of("minecraft:stone_bricks");
    private static final BlockSpec CRACKED_STONE_BRICKS = BlockSpec.of("minecraft:cracked_stone_bricks");
    private static final BlockSpec MOSSY_STONE_BRICKS = BlockSpec.of("minecraft:mossy_stone_bricks");
    private static final BlockSpec CHISELED_STONE_BRICKS = BlockSpec.of("minecraft:chiseled_stone_bricks");
    private static final BlockSpec STONE_BRICK_SLAB = slab("minecraft:stone_brick_slab", "bottom");
    private static final BlockSpec MOSSY_STONE_BRICK_SLAB = slab("minecraft:mossy_stone_brick_slab", "bottom");
    private static final BlockSpec STONE_BRICK_STAIRS_SOUTH = stair("minecraft:stone_brick_stairs", "south", "bottom");
    private static final BlockSpec STONE_BRICK_WALL = BlockSpec.of("minecraft:stone_brick_wall");
    private static final BlockSpec DEEPSLATE_BRICKS = BlockSpec.of("minecraft:deepslate_bricks");
    private static final BlockSpec CRACKED_DEEPSLATE_BRICKS = BlockSpec.of("minecraft:cracked_deepslate_bricks");
    private static final BlockSpec POLISHED_DEEPSLATE = BlockSpec.of("minecraft:polished_deepslate");
    private static final BlockSpec DEEPSLATE_TILES = BlockSpec.of("minecraft:deepslate_tiles");
    private static final BlockSpec CRACKED_DEEPSLATE_TILES = BlockSpec.of("minecraft:cracked_deepslate_tiles");
    private static final BlockSpec TUFF_BRICKS = BlockSpec.of("minecraft:tuff_bricks");
    private static final BlockSpec POLISHED_TUFF = BlockSpec.of("minecraft:polished_tuff");
    private static final BlockSpec TUFF_WALL = BlockSpec.of("minecraft:tuff_wall");
    private static final BlockSpec CHISELED_TUFF_BRICKS = BlockSpec.of("minecraft:chiseled_tuff_bricks");
    private static final BlockSpec TUFF_BRICK_SLAB = slab("minecraft:tuff_brick_slab", "bottom");
    private static final BlockSpec TUFF_BRICK_SLAB_TOP = slab("minecraft:tuff_brick_slab", "top");
    private static final BlockSpec POLISHED_BLACKSTONE_BRICKS = BlockSpec.of("minecraft:polished_blackstone_bricks");
    private static final BlockSpec CRACKED_POLISHED_BLACKSTONE_BRICKS = BlockSpec.of("minecraft:cracked_polished_blackstone_bricks");
    private static final BlockSpec BLACKSTONE_STAIRS_NORTH = stair("minecraft:polished_blackstone_brick_stairs", "north", "bottom");
    private static final BlockSpec BLACKSTONE_STAIRS_SOUTH = stair("minecraft:polished_blackstone_brick_stairs", "south", "bottom");
    private static final BlockSpec BLACKSTONE_SLAB = slab("minecraft:polished_blackstone_brick_slab", "bottom");
    private static final BlockSpec GILDED_BLACKSTONE = BlockSpec.of("minecraft:gilded_blackstone");
    private static final BlockSpec GOLD_BLOCK = BlockSpec.of("minecraft:gold_block");
    private static final BlockSpec YELLOW_WOOL = BlockSpec.of("minecraft:yellow_wool");
    private static final BlockSpec HANGING_SOUL_LANTERN = new BlockSpec("minecraft:soul_lantern", Map.of("hanging", "true"));
    private static final BlockSpec IRON_CHAIN = BlockSpec.of("minecraft:iron_chain");
    private static final BlockSpec IRON_BARS_NS = ironBars(true, false, true, false);
    private static final BlockSpec SPRUCE_FENCE_EAST_WEST = spruceFence(false, true, false, true);
    private static final BlockSpec SPRUCE_FENCE_EAST = spruceFence(false, true, false, false);
    private static final BlockSpec SPRUCE_FENCE_WEST = spruceFence(false, false, false, true);
    private static final BlockSpec SPRUCE_FENCE_POST = spruceFence(false, false, false, false);
    private static final BlockSpec SPRUCE_TRAPDOOR_NORTH = openTrapdoor("north");
    private static final BlockSpec SPRUCE_TRAPDOOR_EAST = openTrapdoor("east");
    private static final BlockSpec SPRUCE_TRAPDOOR_SOUTH = openTrapdoor("south");
    private static final BlockSpec SPRUCE_TRAPDOOR_WEST = openTrapdoor("west");
    private static final BlockSpec SOUL_SOIL = BlockSpec.of("minecraft:soul_soil");
    private static final BlockSpec SOUL_FIRE = BlockSpec.of("minecraft:soul_fire");
    private static final BlockSpec COBWEB = BlockSpec.of("minecraft:cobweb");
    private static final BlockSpec REDSTONE_WIRE = BlockSpec.of("minecraft:redstone_wire");
    private static final BlockSpec RUINED_BANNER_NORTH = new BlockSpec(
            "relicsofthefallen:fallen_king_banner_ruined",
            Map.of("facing", "north")
    );
    private static final BlockSpec RUINED_BANNER_EAST = new BlockSpec(
            "relicsofthefallen:fallen_king_banner_ruined",
            Map.of("facing", "east")
    );
    private static final BlockSpec RUINED_BANNER_WEST = new BlockSpec(
            "relicsofthefallen:fallen_king_banner_ruined",
            Map.of("facing", "west")
    );
    private static final BlockSpec CONTROLLER = new BlockSpec(
            "relicsofthefallen:arena_controller",
            Map.of("active", "false", "facing", "south")
    );

    private final PackOutput.PathProvider structures;

    public FallenKingHallStructureProvider(PackOutput output) {
        structures = output.createPathProvider(PackOutput.Target.DATA_PACK, "structure");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        try {
            write(output, "fallen_king_hall/entrance", entrance().toTag());
            write(output, "fallen_king_hall/antechamber", antechamber().toTag());
            write(output, "fallen_king_hall/boss_room", bossRoom().toTag());
            return CompletableFuture.completedFuture(null);
        } catch (IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    @Override
    public String getName() {
        return "Fallen King Hall structure templates";
    }

    private void write(CachedOutput output, String name, CompoundTag tag) throws IOException {
        byte[] payload;
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            NbtIo.writeCompressed(tag, bytes);
            payload = bytes.toByteArray();
        }

        Path destination = structures.file(RelicsOfTheFallen.id(name), "nbt");
        HashCode hash = Hashing.sha1().hashBytes(payload);
        output.writeIfNeeded(destination, payload, hash);
    }

    private static TemplateBuilder entrance() {
        TemplateBuilder room = new TemplateBuilder(15, 14, 17);

        // The visible floor sits three blocks above the template base. With the matching
        // worldgen height offset this becomes a buried foundation instead of a floating box.
        room.fill(1, 0, 3, 13, FLOOR_Y, 16, DEEPSLATE_BRICKS);
        room.hallShell(1, 13, 3, 16, FLOOR_Y, 11, STONE_BRICKS, DEEPSLATE_TILES);
        room.archway(7, 3, FLOOR_Y);
        room.archway(7, 16, FLOOR_Y);

        // A three-stage, fully supported processional stair follows slopes down
        // instead of leaving the doorway on top of a sheer foundation wall.
        room.fill(4, 0, 0, 10, 0, 2, STONE_BRICKS);
        room.fill(4, 1, 1, 10, 1, 2, STONE_BRICKS);
        room.fill(4, 2, 2, 10, 2, 2, STONE_BRICKS);
        room.fill(4, 1, 0, 10, 1, 0, STONE_BRICK_STAIRS_SOUTH);
        room.fill(4, 2, 1, 10, 2, 1, STONE_BRICK_STAIRS_SOUTH);
        room.fill(4, FLOOR_Y, 2, 10, FLOOR_Y, 2, STONE_BRICK_STAIRS_SOUTH);
        room.fill(5, FLOOR_Y, 3, 9, FLOOR_Y, 3, POLISHED_DEEPSLATE);
        room.set(4, 1, 0, stair("minecraft:mossy_stone_brick_stairs", "south", "bottom"));
        room.set(9, 1, 0, stair("minecraft:mossy_stone_brick_stairs", "south", "bottom"));
        room.set(7, 2, 1, stair("minecraft:mossy_stone_brick_stairs", "south", "bottom"));
        room.set(5, FLOOR_Y, 2, stair("minecraft:mossy_stone_brick_stairs", "south", "bottom"));
        room.set(10, FLOOR_Y, 2, stair("minecraft:mossy_stone_brick_stairs", "south", "bottom"));

        // Twin facade towers, recessed slit windows and a taller central pediment.
        room.fill(1, FLOOR_Y + 1, 2, 3, FLOOR_Y + 7, 4, STONE_BRICKS);
        room.fill(11, FLOOR_Y + 1, 2, 13, FLOOR_Y + 7, 4, STONE_BRICKS);
        room.fill(4, FLOOR_Y + 7, 3, 10, FLOOR_Y + 8, 3, TUFF_BRICKS);
        room.fill(5, FLOOR_Y + 9, 3, 9, FLOOR_Y + 9, 3, STONE_BRICKS);
        room.set(7, FLOOR_Y + 8, 2, CHISELED_TUFF_BRICKS);

        // Symmetric soul braziers replace the former irregular ruin piles beside
        // the stairs. Their buried plinths and the blocks behind them stay solid,
        // so neither side exposes a one-block maintenance-looking cavity.
        for (int x : new int[]{2, 12}) {
            room.fill(x - 1, 0, 1, x + 1, FLOOR_Y - 1, 1, STONE_BRICKS);
            room.fill(x - 1, 0, 2, x + 1, FLOOR_Y, 2, STONE_BRICKS);
            room.set(x - 1, 0, 2, CRACKED_STONE_BRICKS);
            room.set(x + 1, 1, 2, MOSSY_STONE_BRICKS);
            room.set(x, 2, 2, CRACKED_STONE_BRICKS);
            room.set(x - 1, FLOOR_Y, 2, MOSSY_STONE_BRICKS);
            room.fill(x - 1, FLOOR_Y, 1, x + 1, FLOOR_Y, 1, STONE_BRICKS);
            room.set(x, FLOOR_Y + 1, 1, CHISELED_TUFF_BRICKS);
            room.set(x, FLOOR_Y + 2, 1, SOUL_SOIL);
            room.set(x, FLOOR_Y + 3, 1, SOUL_FIRE);
            room.set(x, FLOOR_Y + 2, 0, SPRUCE_TRAPDOOR_NORTH);
            room.set(x + 1, FLOOR_Y + 2, 1, SPRUCE_TRAPDOOR_EAST);
            room.set(x - 1, FLOOR_Y + 2, 1, SPRUCE_TRAPDOOR_WEST);
        }

        // Buttresses and a layered roofline break up every long exterior wall.
        for (int z : new int[]{5, 9, 13, 16}) {
            room.fill(0, FLOOR_Y, z, 1, FLOOR_Y + 5, z + Math.min(1, 16 - z), TUFF_BRICKS);
            room.fill(13, FLOOR_Y, z, 14, FLOOR_Y + 5, z + Math.min(1, 16 - z), TUFF_BRICKS);
            room.set(0, FLOOR_Y + 6, z, STONE_BRICK_SLAB);
            room.set(14, FLOOR_Y + 6, z, STONE_BRICK_SLAB);
        }
        room.fill(4, 12, 4, 10, 12, 15, TUFF_BRICKS);
        room.fill(5, 13, 5, 9, 13, 14, STONE_BRICK_SLAB);
        for (int z = 4; z <= 16; z += 2) {
            room.set(1, 12, z, STONE_BRICK_WALL);
            room.set(13, 12, z, STONE_BRICK_WALL);
        }
        room.set(4, 12, 14, AIR);
        room.set(5, 12, 14, AIR);
        room.set(4, 13, 14, AIR);

        // Interior rhythm: dark piers, carved capitals, floor inlays and hanging lights.
        for (int z : new int[]{6, 10, 14}) {
            room.decoratedColumn(2, z, FLOOR_Y + 1, FLOOR_Y + 7, POLISHED_TUFF, CHISELED_TUFF_BRICKS);
            room.decoratedColumn(12, z, FLOOR_Y + 1, FLOOR_Y + 7, POLISHED_TUFF, CHISELED_TUFF_BRICKS);
            room.fill(3, FLOOR_Y + 7, z, 11, FLOOR_Y + 7, z, TUFF_BRICKS);
            room.fill(4, FLOOR_Y + 6, z, 10, FLOOR_Y + 6, z, TUFF_BRICK_SLAB_TOP);
        }
        for (int z = 4; z <= 15; z++) {
            room.set(7, FLOOR_Y, z, z % 4 == 0 ? GILDED_BLACKSTONE : POLISHED_BLACKSTONE_BRICKS);
        }
        for (int z : new int[]{7, 12}) {
            room.set(7, FLOOR_Y + 7, z, IRON_CHAIN);
            room.set(7, FLOOR_Y + 6, z, HANGING_SOUL_LANTERN);
        }

        // Visible interior ceiling webs, kept high enough to never obstruct the route.
        for (int[] point : new int[][]{{2, 4}, {12, 4}, {2, 15}, {12, 15}}) {
            room.set(point[0], 10, point[1], COBWEB);
        }
        for (int[] point : new int[][]{{3, 6}, {11, 10}, {3, 14}}) {
            room.set(point[0], 9, point[1], COBWEB);
        }

        room.stoneBrickFoundationVeneer(1, 13, 3, 16, 0, FLOOR_Y, 41);
        room.weatherShell(1, 13, 3, 16, FLOOR_Y, 11, 2);
        room.weatherStoneBricks(1, 13, FLOOR_Y + 1, 12, 2, 16, 17, 4);
        room.jigsaw(
                7, FLOOR_Y + 1, 16,
                "south_up",
                "relicsofthefallen:entrance_exit",
                "relicsofthefallen:antechamber",
                "relicsofthefallen:fallen_king_hall/antechamber"
        );
        return room;
    }

    private static TemplateBuilder antechamber() {
        TemplateBuilder room = new TemplateBuilder(17, 14, 17);
        room.fill(0, 0, 0, 16, FLOOR_Y, 16, DEEPSLATE_BRICKS);
        room.hallShell(0, 16, 0, 16, FLOOR_Y, 12, STONE_BRICKS, DEEPSLATE_TILES);
        room.archway(8, 0, FLOOR_Y);
        room.archway(8, 16, FLOOR_Y);

        // A sunken-looking heraldic floor without an actual navigation drop.
        room.fill(3, FLOOR_Y, 3, 13, FLOOR_Y, 13, POLISHED_BLACKSTONE_BRICKS);
        room.fill(5, FLOOR_Y, 5, 11, FLOOR_Y, 11, DEEPSLATE_TILES);
        room.fill(7, FLOOR_Y, 4, 9, FLOOR_Y, 12, POLISHED_BLACKSTONE_BRICKS);
        room.fill(4, FLOOR_Y, 7, 12, FLOOR_Y, 9, POLISHED_BLACKSTONE_BRICKS);
        room.set(8, FLOOR_Y, 8, GILDED_BLACKSTONE);
        room.set(8, FLOOR_Y, 5, CHISELED_TUFF_BRICKS);
        room.set(8, FLOOR_Y, 11, CHISELED_TUFF_BRICKS);
        room.set(5, FLOOR_Y, 8, CHISELED_TUFF_BRICKS);
        room.set(11, FLOOR_Y, 8, CHISELED_TUFF_BRICKS);

        // Deep wall bays make the chamber read as an octagonal crossing.
        for (int z : new int[]{3, 8, 13}) {
            room.decoratedColumn(2, z, FLOOR_Y + 1, FLOOR_Y + 7, POLISHED_TUFF, CHISELED_TUFF_BRICKS);
            room.decoratedColumn(14, z, FLOOR_Y + 1, FLOOR_Y + 7, POLISHED_TUFF, CHISELED_TUFF_BRICKS);
        }
        for (int z : new int[]{5, 11}) {
            room.fill(0, FLOOR_Y + 2, z - 1, 0, FLOOR_Y + 5, z + 1, POLISHED_DEEPSLATE);
            room.fill(16, FLOOR_Y + 2, z - 1, 16, FLOOR_Y + 5, z + 1, POLISHED_DEEPSLATE);
        }
        for (int z : new int[]{3, 13}) {
            room.fenceLanternBracket(2, z, FLOOR_Y + 6, 1);
            room.fenceLanternBracket(14, z, FLOOR_Y + 6, -1);
        }
        room.fill(3, FLOOR_Y + 8, 3, 13, FLOOR_Y + 8, 3, TUFF_BRICKS);
        room.fill(3, FLOOR_Y + 8, 13, 13, FLOOR_Y + 8, 13, TUFF_BRICKS);
        room.fill(3, FLOOR_Y + 8, 4, 3, FLOOR_Y + 8, 12, TUFF_BRICKS);
        room.fill(13, FLOOR_Y + 8, 4, 13, FLOOR_Y + 8, 12, TUFF_BRICKS);

        // Four side reliquary plinths leave the center of the sealed roof clean.
        for (int[] point : new int[][]{{3, 5}, {13, 5}, {3, 11}, {13, 11}}) {
            room.set(point[0], FLOOR_Y + 1, point[1], CHISELED_STONE_BRICKS);
            room.set(point[0], FLOOR_Y + 2, point[1], BLACKSTONE_SLAB);
        }
        room.fill(5, 13, 5, 11, 13, 11, STONE_BRICK_SLAB);

        for (int[] point : new int[][]{{1, 1}, {15, 1}, {1, 15}, {15, 15}}) {
            room.set(point[0], 11, point[1], COBWEB);
        }
        for (int[] point : new int[][]{{3, 8}, {13, 8}, {3, 13}}) {
            room.set(point[0], 10, point[1], COBWEB);
        }

        room.stoneBrickFoundationVeneer(0, 16, 0, 16, 0, FLOOR_Y, 53);
        room.weatherShell(0, 16, 0, 16, FLOOR_Y, 12, 5);
        room.weatherStoneBricks(0, 16, FLOOR_Y + 1, 12, 0, 16, 31, 4);
        room.jigsaw(
                8, FLOOR_Y + 1, 0,
                "north_up",
                "relicsofthefallen:antechamber",
                "minecraft:empty",
                "minecraft:empty"
        );
        room.jigsaw(
                8, FLOOR_Y + 1, 16,
                "south_up",
                "relicsofthefallen:antechamber_exit",
                "relicsofthefallen:boss_room",
                "relicsofthefallen:fallen_king_hall/boss_room"
        );
        return room;
    }

    private static TemplateBuilder bossRoom() {
        TemplateBuilder room = new TemplateBuilder(25, 17, 31);

        room.fill(2, FLOOR_Y + 1, 1, 22, 14, 29, AIR);
        room.fill(1, 0, 0, 23, FLOOR_Y, 30, DEEPSLATE_BRICKS);
        room.fill(1, FLOOR_Y, 0, 23, FLOOR_Y, 30, DEEPSLATE_TILES);
        room.fill(1, FLOOR_Y + 1, 0, 23, 14, 0, STONE_BRICKS);
        room.fill(1, FLOOR_Y + 1, 30, 23, 14, 30, STONE_BRICKS);
        room.fill(1, FLOOR_Y + 1, 1, 1, 12, 29, STONE_BRICKS);
        room.fill(23, FLOOR_Y + 1, 1, 23, 12, 29, STONE_BRICKS);

        // Basilica profile: low side aisles, raised nave and clerestory windows.
        room.fill(1, 13, 0, 6, 13, 30, STONE_BRICKS);
        room.fill(18, 13, 0, 23, 13, 30, STONE_BRICKS);
        room.fill(7, 15, 0, 17, 15, 30, TUFF_BRICKS);
        room.fill(7, 13, 0, 7, 14, 30, TUFF_BRICKS);
        room.fill(17, 13, 0, 17, 14, 30, TUFF_BRICKS);
        for (int centerZ : new int[]{6, 15, 24}) {
            room.fill(7, 13, centerZ - 1, 7, 14, centerZ + 1, IRON_BARS_NS);
            room.fill(17, 13, centerZ - 1, 17, 14, centerZ + 1, IRON_BARS_NS);
        }
        room.fill(8, 16, 1, 16, 16, 29, STONE_BRICK_SLAB);

        room.archway(12, 0, FLOOR_Y);

        // Side buttresses remain visible from outside and root the long hall in the terrain.
        for (int z : new int[]{2, 7, 12, 17, 22, 27, 29}) {
            room.fill(0, FLOOR_Y, z, 2, FLOOR_Y + 6, Math.min(z + 1, 30), TUFF_BRICKS);
            room.fill(22, FLOOR_Y, z, 24, FLOOR_Y + 6, Math.min(z + 1, 30), TUFF_BRICKS);
            room.set(0, FLOOR_Y + 7, z, STONE_BRICK_SLAB);
            room.set(24, FLOOR_Y + 7, z, STONE_BRICK_SLAB);
        }

        // Processional aisle and a readable crest at the controller tile.
        room.fill(9, FLOOR_Y, 2, 15, FLOOR_Y, 25, POLISHED_BLACKSTONE_BRICKS);
        room.fill(11, FLOOR_Y, 2, 13, FLOOR_Y, 25, DEEPSLATE_TILES);
        for (int z = 4; z <= 24; z += 4) {
            room.set(12, FLOOR_Y, z, GILDED_BLACKSTONE);
            room.set(10, FLOOR_Y, z, CHISELED_TUFF_BRICKS);
            room.set(14, FLOOR_Y, z, CHISELED_TUFF_BRICKS);
        }
        room.set(12, FLOOR_Y, 22, CONTROLLER);

        // Columned side aisles, architraves and transverse ceiling ribs.
        for (int z : new int[]{4, 9, 14, 19, 24, 28}) {
            room.decoratedColumn(4, z, FLOOR_Y + 1, FLOOR_Y + 8, POLISHED_TUFF, CHISELED_TUFF_BRICKS);
            room.decoratedColumn(20, z, FLOOR_Y + 1, FLOOR_Y + 8, POLISHED_TUFF, CHISELED_TUFF_BRICKS);
            room.fill(5, FLOOR_Y + 8, z, 8, FLOOR_Y + 8, z, TUFF_BRICKS);
            room.fill(16, FLOOR_Y + 8, z, 19, FLOOR_Y + 8, z, TUFF_BRICKS);
        }
        for (int z : new int[]{4, 14, 24}) {
            room.fenceLanternBracket(4, z, FLOOR_Y + 7, 1);
            room.fenceLanternBracket(20, z, FLOOR_Y + 7, -1);
        }
        for (int z : new int[]{6, 11, 16, 21}) {
            room.fill(7, 12, z, 17, 12, z, TUFF_BRICKS);
            room.fill(8, 11, z, 16, 11, z, TUFF_BRICK_SLAB_TOP);
            room.fill(12, 13, z, 12, 14, z, IRON_CHAIN);
            room.set(12, 12, z, HANGING_SOUL_LANTERN);
        }

        // The blackstone dais fully covers the deepslate floor, including beneath
        // the throne, so no mismatched base blocks show through stair gaps.
        room.fill(7, FLOOR_Y, 25, 17, FLOOR_Y, 29, POLISHED_BLACKSTONE_BRICKS);
        room.fill(7, FLOOR_Y, 25, 17, FLOOR_Y, 25, BLACKSTONE_STAIRS_NORTH);
        room.fill(7, FLOOR_Y + 1, 26, 17, FLOOR_Y + 1, 29, POLISHED_BLACKSTONE_BRICKS);
        room.fill(9, FLOOR_Y + 1, 26, 15, FLOOR_Y + 1, 26, YELLOW_WOOL);
        room.fill(9, FLOOR_Y + 1, 27, 15, FLOOR_Y + 1, 27, BLACKSTONE_STAIRS_NORTH);
        room.fill(9, FLOOR_Y + 2, 28, 15, FLOOR_Y + 2, 29, POLISHED_BLACKSTONE_BRICKS);

        // A readable throne: stair-shaped seat, raised arms and a tall upholstered
        // back framed in gilded blackstone rather than a flat gold rectangle.
        room.set(12, FLOOR_Y + 3, 28, BLACKSTONE_STAIRS_SOUTH);
        room.set(11, FLOOR_Y + 3, 28, GILDED_BLACKSTONE);
        room.set(13, FLOOR_Y + 3, 28, GILDED_BLACKSTONE);
        room.set(11, FLOOR_Y + 4, 28, BLACKSTONE_SLAB);
        room.set(13, FLOOR_Y + 4, 28, BLACKSTONE_SLAB);
        room.fill(11, FLOOR_Y + 3, 29, 13, FLOOR_Y + 7, 29, POLISHED_BLACKSTONE_BRICKS);
        room.fill(11, FLOOR_Y + 4, 29, 11, FLOOR_Y + 7, 29, GILDED_BLACKSTONE);
        room.fill(13, FLOOR_Y + 4, 29, 13, FLOOR_Y + 7, 29, GILDED_BLACKSTONE);
        room.set(12, FLOOR_Y + 4, 29, YELLOW_WOOL);
        room.set(12, FLOOR_Y + 5, 29, YELLOW_WOOL);
        room.set(12, FLOOR_Y + 6, 29, GOLD_BLOCK);
        room.set(10, FLOOR_Y + 7, 29, GILDED_BLACKSTONE);
        room.set(14, FLOOR_Y + 7, 29, GILDED_BLACKSTONE);
        room.fill(11, FLOOR_Y + 8, 29, 13, FLOOR_Y + 8, 29, GILDED_BLACKSTONE);
        room.fill(8, FLOOR_Y + 2, 29, 9, FLOOR_Y + 9, 29, POLISHED_TUFF);
        room.fill(15, FLOOR_Y + 2, 29, 16, FLOOR_Y + 9, 29, POLISHED_TUFF);
        room.fill(8, FLOOR_Y + 9, 29, 16, FLOOR_Y + 9, 29, TUFF_BRICKS);
        room.fill(9, FLOOR_Y + 3, 30, 15, FLOOR_Y + 9, 30, POLISHED_BLACKSTONE_BRICKS);
        room.set(12, FLOOR_Y + 9, 30, GOLD_BLOCK);
        room.set(11, FLOOR_Y + 8, 30, GOLD_BLOCK);
        room.set(13, FLOOR_Y + 8, 30, GOLD_BLOCK);
        room.set(10, FLOOR_Y + 7, 30, GOLD_BLOCK);
        room.set(14, FLOOR_Y + 7, 30, GOLD_BLOCK);

        // Six fallen royal standards frame the approach: two flank the throne,
        // while the second and fourth column pairs carry matching aisle banners.
        // Their two-block-tall models hang down from these single anchor blocks.
        room.set(9, FLOOR_Y + 6, 28, RUINED_BANNER_NORTH);
        room.set(15, FLOOR_Y + 6, 28, RUINED_BANNER_NORTH);
        for (int z : new int[]{9, 19}) {
            room.set(5, FLOOR_Y + 6, z, RUINED_BANNER_EAST);
            room.set(19, FLOOR_Y + 6, z, RUINED_BANNER_WEST);
        }

        // Soul braziers establish the throne as the visual focus even before the boss exists.
        for (int x : new int[]{7, 17}) {
            room.set(x, FLOOR_Y + 2, 27, CHISELED_TUFF_BRICKS);
            room.set(x, FLOOR_Y + 3, 27, SOUL_SOIL);
            room.set(x, FLOOR_Y + 4, 27, SOUL_FIRE);
            room.set(x, FLOOR_Y + 3, 26, SPRUCE_TRAPDOOR_NORTH);
            room.set(x + 1, FLOOR_Y + 3, 27, SPRUCE_TRAPDOOR_EAST);
            room.set(x, FLOOR_Y + 3, 28, SPRUCE_TRAPDOOR_SOUTH);
            room.set(x - 1, FLOOR_Y + 3, 27, SPRUCE_TRAPDOOR_WEST);
        }

        // Cobwebs stay where abandoned webs belong: against the upper room
        // corners and roof edges, never floating at eye level beside a column.
        room.set(2, 12, 1, COBWEB);
        room.set(22, 12, 29, COBWEB);
        room.set(8, 14, 29, COBWEB);
        room.set(16, 14, 1, COBWEB);
        room.set(2, 12, 8, COBWEB);
        room.set(22, 12, 21, COBWEB);
        room.set(8, 14, 10, COBWEB);
        room.set(16, 14, 20, COBWEB);
        room.set(3, 11, 9, COBWEB);
        room.set(21, 11, 19, COBWEB);
        room.set(8, 14, 5, COBWEB);
        room.set(16, 14, 25, COBWEB);

        // Old ritual traces are visible only in the ruined room. The arena
        // controller temporarily removes them during the former-glory vision
        // and restores their exact wire states when the vision collapses. The
        // final four form a loose pair on either side of the throne.
        for (int[] point : new int[][]{
                {5, 6}, {19, 7}, {16, 10}, {6, 12}, {18, 16}, {5, 22}, {19, 24},
                {6, 26}, {18, 26}, {6, 29}, {18, 29}
        }) {
            room.set(point[0], FLOOR_Y + 1, point[1], REDSTONE_WIRE);
        }

        room.set(5, FLOOR_Y, 12, CRACKED_DEEPSLATE_TILES);
        room.set(19, FLOOR_Y, 18, CRACKED_DEEPSLATE_TILES);
        room.set(1, FLOOR_Y + 2, 20, MOSSY_STONE_BRICKS);
        room.set(23, FLOOR_Y + 3, 7, MOSSY_STONE_BRICKS);
        room.set(8, FLOOR_Y + 1, 26, CRACKED_POLISHED_BLACKSTONE_BRICKS);
        room.stoneBrickFoundationVeneer(1, 23, 0, 30, 0, FLOOR_Y, 67);
        room.weatherShell(1, 23, 0, 30, FLOOR_Y, 15, 11);
        room.weatherStoneBricks(0, 24, FLOOR_Y + 1, 15, 0, 30, 47, 5);
        room.weatherStoneBrickSlabs(0, 24, 0, 16, 0, 30, 79);
        room.jigsaw(
                12, FLOOR_Y + 1, 0,
                "north_up",
                "relicsofthefallen:boss_room",
                "minecraft:empty",
                "minecraft:empty"
        );
        return room;
    }

    private static BlockSpec stair(String name, String facing, String half) {
        return new BlockSpec(name, Map.of("facing", facing, "half", half));
    }

    private static BlockSpec slab(String name, String type) {
        return new BlockSpec(name, Map.of("type", type));
    }

    private static BlockSpec ironBars(boolean north, boolean east, boolean south, boolean west) {
        return new BlockSpec(
                "minecraft:iron_bars",
                Map.of(
                        "north", Boolean.toString(north),
                        "east", Boolean.toString(east),
                        "south", Boolean.toString(south),
                        "west", Boolean.toString(west),
                        "waterlogged", "false"
                )
        );
    }

    private static BlockSpec spruceFence(boolean north, boolean east, boolean south, boolean west) {
        return new BlockSpec(
                "minecraft:spruce_fence",
                Map.of(
                        "north", Boolean.toString(north),
                        "east", Boolean.toString(east),
                        "south", Boolean.toString(south),
                        "west", Boolean.toString(west),
                        "waterlogged", "false"
                )
        );
    }

    private static BlockSpec openTrapdoor(String facing) {
        return new BlockSpec(
                "minecraft:spruce_trapdoor",
                Map.of(
                        "facing", facing,
                        "half", "bottom",
                        "open", "true",
                        "powered", "false",
                        "waterlogged", "false"
                )
        );
    }

    private record BlockSpec(String name, Map<String, String> properties) {
        private static BlockSpec of(String name) {
            return new BlockSpec(name, Map.of());
        }

        private CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Name", name);
            if (!properties.isEmpty()) {
                CompoundTag propertyTag = new CompoundTag();
                properties.forEach(propertyTag::putString);
                tag.put("Properties", propertyTag);
            }
            return tag;
        }
    }

    private record Pos(int x, int y, int z) {
        private ListTag toTag() {
            ListTag tag = new ListTag();
            tag.add(IntTag.valueOf(x));
            tag.add(IntTag.valueOf(y));
            tag.add(IntTag.valueOf(z));
            return tag;
        }
    }

    private record BlockInfo(BlockSpec state, CompoundTag nbt) {
    }

    private static final class TemplateBuilder {
        private static final BlockSpec JIGSAW_NORTH = new BlockSpec("minecraft:jigsaw", Map.of("orientation", "north_up"));
        private static final BlockSpec JIGSAW_SOUTH = new BlockSpec("minecraft:jigsaw", Map.of("orientation", "south_up"));

        private final int sizeX;
        private final int sizeY;
        private final int sizeZ;
        private final LinkedHashMap<Pos, BlockInfo> blocks = new LinkedHashMap<>();

        private TemplateBuilder(int sizeX, int sizeY, int sizeZ) {
            this.sizeX = sizeX;
            this.sizeY = sizeY;
            this.sizeZ = sizeZ;
        }

        private void hallShell(
                int minX,
                int maxX,
                int minZ,
                int maxZ,
                int floorY,
                int roofY,
                BlockSpec walls,
                BlockSpec floor
        ) {
            // Only the actual room volume contains explicit air. Positions outside the
            // building are omitted from the template, so normal pool placement clears
            // hills from the interior without carving a rectangular hole around it.
            fill(minX + 1, floorY + 1, minZ + 1, maxX - 1, roofY - 1, maxZ - 1, AIR);
            fill(minX, floorY, minZ, maxX, floorY, maxZ, floor);
            fill(minX, roofY, minZ, maxX, roofY, maxZ, walls);
            fill(minX, floorY + 1, minZ, minX, roofY - 1, maxZ, walls);
            fill(maxX, floorY + 1, minZ, maxX, roofY - 1, maxZ, walls);
            fill(minX + 1, floorY + 1, minZ, maxX - 1, roofY - 1, minZ, walls);
            fill(minX + 1, floorY + 1, maxZ, maxX - 1, roofY - 1, maxZ, walls);
        }

        private void archway(int centerX, int z, int floorY) {
            fill(centerX - 1, floorY + 1, z, centerX + 1, floorY + 4, z, AIR);
            fill(centerX - 2, floorY + 1, z, centerX - 2, floorY + 3, z, CHISELED_TUFF_BRICKS);
            fill(centerX + 2, floorY + 1, z, centerX + 2, floorY + 3, z, CHISELED_TUFF_BRICKS);
            set(centerX - 2, floorY + 4, z, TUFF_BRICKS);
            set(centerX + 2, floorY + 4, z, TUFF_BRICKS);
            fill(centerX - 1, floorY + 5, z, centerX + 1, floorY + 5, z, CHISELED_TUFF_BRICKS);
        }

        private void decoratedColumn(int x, int z, int minY, int maxY, BlockSpec shaft, BlockSpec capital) {
            set(x, minY, z, capital);
            if (maxY - minY > 1) {
                fill(x, minY + 1, z, x, maxY - 1, z, shaft);
                set(x, minY + 2, z, TUFF_WALL);
                if (maxY - minY >= 6 && Math.floorMod(x + z, 3) != 0) {
                    set(x, minY + 4, z, TUFF_WALL);
                }
            }
            set(x, maxY, z, capital);
        }

        private void fenceLanternBracket(int columnX, int z, int y, int direction) {
            int middleX = columnX + direction;
            int endX = columnX + direction * 2;
            set(middleX, y, z, SPRUCE_FENCE_EAST_WEST);
            set(endX, y, z, direction > 0 ? SPRUCE_FENCE_WEST : SPRUCE_FENCE_EAST);
            set(endX, y - 1, z, SPRUCE_FENCE_POST);
            set(endX, y - 2, z, HANGING_SOUL_LANTERN);
        }

        private void weatherShell(
                int minX,
                int maxX,
                int minZ,
                int maxZ,
                int floorY,
                int roofY,
                int offset
        ) {
            int wallHeight = Math.max(2, roofY - floorY - 1);
            for (int z = minZ + 1; z < maxZ; z++) {
                int leftY = floorY + 1 + Math.floorMod(z + offset, wallHeight);
                int rightY = floorY + 1 + Math.floorMod(z * 2 + offset, wallHeight);
                if ((z + offset) % 3 == 0) {
                    replaceIf(minX, leftY, z, STONE_BRICKS, MOSSY_STONE_BRICKS);
                }
                if ((z + offset) % 4 == 0) {
                    replaceIf(maxX, rightY, z, STONE_BRICKS, CRACKED_STONE_BRICKS);
                }
                if ((z + offset) % 5 == 0) {
                    int roofX = minX + 1 + Math.floorMod(z * 3 + offset, Math.max(1, maxX - minX - 1));
                    replaceIf(roofX, roofY, z, STONE_BRICKS, CRACKED_STONE_BRICKS);
                    replaceIf(roofX, roofY, z, TUFF_BRICKS, CRACKED_STONE_BRICKS);
                }
            }

            for (int x = minX + 1; x < maxX; x++) {
                if ((x + offset) % 4 == 0) {
                    int floorZ = minZ + 1 + Math.floorMod(x * 2 + offset, Math.max(1, maxZ - minZ - 1));
                    replaceIf(x, floorY, floorZ, DEEPSLATE_TILES, CRACKED_DEEPSLATE_TILES);
                    replaceIf(x, floorY, floorZ, DEEPSLATE_BRICKS, CRACKED_DEEPSLATE_BRICKS);
                }
            }
        }

        private void weatherStoneBricks(
                int minX,
                int maxX,
                int minY,
                int maxY,
                int minZ,
                int maxZ,
                int salt,
                int weatheredTenths
        ) {
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        int patch = Math.floorMod((x / 2) * 31 + (y / 2) * 17 + (z / 2) * 13 + salt, 10);
                        if (patch < weatheredTenths) {
                            replaceIf(
                                    x,
                                    y,
                                    z,
                                    STONE_BRICKS,
                                    patch % 2 == 0 ? MOSSY_STONE_BRICKS : CRACKED_STONE_BRICKS
                            );
                        }
                    }
                }
            }
        }

        private void stoneBrickFoundationVeneer(
                int minX,
                int maxX,
                int minZ,
                int maxZ,
                int minY,
                int maxY,
                int salt
        ) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    set(minX, y, z, foundationBrick(minX, y, z, salt));
                    set(maxX, y, z, foundationBrick(maxX, y, z, salt));
                }
                for (int x = minX + 1; x < maxX; x++) {
                    set(x, y, minZ, foundationBrick(x, y, minZ, salt));
                    set(x, y, maxZ, foundationBrick(x, y, maxZ, salt));
                }
            }
        }

        private BlockSpec foundationBrick(int x, int y, int z, int salt) {
            int patch = Math.floorMod(x * 31 + y * 17 + z * 13 + salt, 10);
            if (patch < 2) {
                return MOSSY_STONE_BRICKS;
            }
            if (patch < 4) {
                return CRACKED_STONE_BRICKS;
            }
            return STONE_BRICKS;
        }

        private void weatherStoneBrickSlabs(
                int minX,
                int maxX,
                int minY,
                int maxY,
                int minZ,
                int maxZ,
                int salt
        ) {
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        int patch = Math.floorMod((x / 2) * 19 + (y / 2) * 23 + (z / 2) * 29 + salt, 10);
                        if (patch < 4) {
                            replaceIf(x, y, z, STONE_BRICK_SLAB, MOSSY_STONE_BRICK_SLAB);
                        }
                    }
                }
            }
        }

        private void replaceIf(int x, int y, int z, BlockSpec expected, BlockSpec replacement) {
            BlockInfo current = blocks.get(new Pos(x, y, z));
            if (current != null && current.state.equals(expected)) {
                set(x, y, z, replacement);
            }
        }

        private void fill(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, BlockSpec state) {
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        set(x, y, z, state);
                    }
                }
            }
        }

        private void set(int x, int y, int z, BlockSpec state) {
            if (x < 0 || x >= sizeX || y < 0 || y >= sizeY || z < 0 || z >= sizeZ) {
                throw new IllegalArgumentException(
                        "Block outside template bounds: " + x + "," + y + "," + z
                                + " for " + sizeX + "x" + sizeY + "x" + sizeZ
                );
            }
            blocks.put(new Pos(x, y, z), new BlockInfo(state, null));
        }

        private void jigsaw(int x, int y, int z, String orientation, String name, String target, String pool) {
            CompoundTag nbt = new CompoundTag();
            nbt.putString("name", name);
            nbt.putString("target", target);
            nbt.putString("pool", pool);
            nbt.putString("final_state", "minecraft:air");
            nbt.putString("joint", "aligned");
            nbt.putInt("placement_priority", 0);
            nbt.putInt("selection_priority", 0);
            BlockSpec state = switch (orientation) {
                case "north_up" -> JIGSAW_NORTH;
                case "south_up" -> JIGSAW_SOUTH;
                default -> throw new IllegalArgumentException("Unsupported jigsaw orientation: " + orientation);
            };
            blocks.put(new Pos(x, y, z), new BlockInfo(state, nbt));
        }

        private CompoundTag toTag() {
            LinkedHashMap<BlockSpec, Integer> palette = new LinkedHashMap<>();
            blocks.values().forEach(info -> palette.computeIfAbsent(info.state, ignored -> palette.size()));

            ListTag paletteTag = new ListTag();
            palette.keySet().forEach(state -> paletteTag.add(state.toTag()));

            ListTag blocksTag = new ListTag();
            blocks.forEach((pos, info) -> {
                CompoundTag blockTag = new CompoundTag();
                blockTag.put("pos", pos.toTag());
                blockTag.putInt("state", palette.get(info.state));
                if (info.nbt != null) {
                    blockTag.put("nbt", info.nbt);
                }
                blocksTag.add(blockTag);
            });

            CompoundTag root = new CompoundTag();
            root.put("size", new Pos(sizeX, sizeY, sizeZ).toTag());
            root.put("palette", paletteTag);
            root.put("blocks", blocksTag);
            root.put("entities", new ListTag());
            return NbtUtils.addCurrentDataVersion(root);
        }
    }
}
