package com.wardanger.relicsofthefallen.content.boss;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.registry.ModEntities;
import com.wardanger.relicsofthefallen.registry.ModStructureTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/** Keeps the Hall boss-exclusive and prevents mobs or golems selecting him. */
@EventBusSubscriber(modid = RelicsOfTheFallen.MOD_ID)
public final class HallMobRules {
    private HallMobRules() {
    }

    @SubscribeEvent
    public static void blockHostilePlacement(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getEntityType().getCategory() == MobCategory.MONSTER
                && event.getEntityType() != ModEntities.FALLEN_KING.get()
                && event.getEntityType() != ModEntities.FALLEN_SUBJECT.get()
                && isInsideFallenKingHall(event.getLevel(), event.getPos())) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void blockHostilePosition(MobSpawnEvent.PositionCheck event) {
        if (event.getEntity() instanceof Monster
                && !(event.getEntity() instanceof FallenKingBoss)
                && !(event.getEntity() instanceof FallenSubject)
                && isInsideFallenKingHall(event.getLevel(), event.getEntity().blockPosition())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void protectBossFromTargeting(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof FallenKingBoss
                || event.getNewAboutToBeSetTarget() instanceof FallenSubject) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    private static boolean isInsideFallenKingHall(ServerLevelAccessor level, BlockPos pos) {
        return level.getLevel()
                .structureManager()
                .getStructureWithPieceAt(pos, ModStructureTags.FALLEN_KING_HALLS)
                .isValid();
    }
}
