package com.wardanger.relicsofthefallen.content.boss;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

/** A dead courtier still sworn to the Fallen King and his ruined hall. */
public final class FallenSubject extends Zombie {
    public FallenSubject(EntityType<? extends FallenSubject> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 8;
        this.setPersistenceRequired();
        this.setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ARMOR, 18.0)
                .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0);
    }

    /** Equips blackened royal guard plate with a real vanilla gold armor trim. */
    public void equipGuardLoadout(ServerLevel level, ResourceKey<TrimPattern> patternKey) {
        var trimMaterial = level.registryAccess()
                .lookupOrThrow(Registries.TRIM_MATERIAL)
                .get(TrimMaterials.GOLD)
                .orElseThrow();
        var trimPattern = level.registryAccess()
                .lookupOrThrow(Registries.TRIM_PATTERN)
                .get(patternKey)
                .orElseThrow();
        ArmorTrim goldTrim = new ArmorTrim(trimMaterial, trimPattern);

        equipTrimmed(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET), goldTrim);
        equipTrimmed(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE), goldTrim);
        equipTrimmed(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS), goldTrim);
        equipTrimmed(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS), goldTrim);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    private void equipTrimmed(EquipmentSlot slot, ItemStack armor, ArmorTrim trim) {
        armor.set(DataComponents.TRIM, trim);
        // Keep the blackened-netherite appearance and trim rendering without
        // inheriting a full netherite set's excessive combat protection.
        armor.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        this.setItemSlot(slot, armor);
        this.setDropChance(slot, 0.0F);
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return target instanceof Player && super.canAttack(target);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof IronGolem || attacker instanceof FallenKingBoss || attacker instanceof FallenSubject) {
            return false;
        }
        return super.hurtServer(level, source, amount);
    }
}
