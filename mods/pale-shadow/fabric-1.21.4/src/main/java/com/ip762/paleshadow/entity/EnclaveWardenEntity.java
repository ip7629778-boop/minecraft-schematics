package com.ip762.paleshadow.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Armored dark-village sentinel patrolling the Hollow Enclave compound.
 * Holds territory discipline until a player actually enters the compound area
 * or attacks a defender — then engages in full combat.
 */
public class EnclaveWardenEntity extends Monster {
    private BlockPos enclaveCenter = null;
    private int enclaveRadius = 26;
    private boolean compoundPvPActive = false;

    public EnclaveWardenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 22;
        this.setPersistenceRequired();
        this.getNavigation().setCanFloat(true);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.12f);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.05f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 44.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 7.5)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    public void setEnclaveTerritory(BlockPos center, int radius) {
        this.enclaveCenter = center;
        this.enclaveRadius = Math.max(14, radius);
    }

    public void activateCompoundPvP(LivingEntity intruder) {
        this.compoundPvPActive = true;
        if (intruder != null) {
            this.setTarget(intruder);
        }
    }

    private boolean isIntruderInCompound(LivingEntity entity) {
        if (compoundPvPActive) return true;
        if (enclaveCenter == null) return true;
        return entity.blockPosition().closerThan(enclaveCenter, enclaveRadius + 1.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 28.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, Player.class, 10, true, false,
                (living, lvl) -> isIntruderInCompound(living)
        ));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker) {
            this.compoundPvPActive = true;
            BlockPos center = enclaveCenter != null ? enclaveCenter : this.blockPosition();
            AABB box = new AABB(center).inflate(enclaveRadius + 20.0);
            for (ShadowScoutEntity scout : level.getEntitiesOfClass(ShadowScoutEntity.class, box)) {
                scout.activateCompoundPvP(attacker);
            }
            for (PaleRivalEntity rival : level.getEntitiesOfClass(PaleRivalEntity.class, box)) {
                rival.activateCompoundPvP(attacker);
            }
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("compoundPvPActive", compoundPvPActive);
        tag.putInt("enclaveRadius", enclaveRadius);
        if (enclaveCenter != null) tag.putLong("enclaveCenter", enclaveCenter.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.compoundPvPActive = tag.getBoolean("compoundPvPActive");
        if (tag.contains("enclaveRadius")) this.enclaveRadius = Math.max(14, tag.getInt("enclaveRadius"));
        if (tag.contains("enclaveCenter")) this.enclaveCenter = BlockPos.of(tag.getLong("enclaveCenter"));
    }
}
