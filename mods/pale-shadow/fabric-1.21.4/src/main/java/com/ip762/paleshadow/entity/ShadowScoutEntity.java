package com.ip762.paleshadow.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hooded lookout stalker. In the wild, silently watches the player and dissolves
 * into dark ash if stared at. In the Hollow Enclave, spots intruders and sounds
 * a haunting warning bell that alerts nearby Wardens and the Pale Rival.
 */
public class ShadowScoutEntity extends Monster {
    private boolean enclaveWatch = false;
    private int stareTicks = 0;
    private int lifeTicks = 0;
    private int alarmCooldown = 0;

    public ShadowScoutEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 14;
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.05f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.ATTACK_DAMAGE, 4.5)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override
            public boolean canUse() {
                return enclaveWatch && super.canUse();
            }
        });
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 48.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return enclaveWatch && super.canUse();
            }
        });
    }

    public void setEnclaveWatch(boolean watch) {
        this.enclaveWatch = watch;
        if (watch) {
            this.setPersistenceRequired();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.random.nextInt(8) == 0) {
                this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.2, this.getZ(), 0, 0.015, 0);
            }
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) return;

        if (alarmCooldown > 0) alarmCooldown--;

        if (!enclaveWatch) {
            lifeTicks++;
            Player player = serverLevel.getNearestPlayer(this, 80.0);
            if (player == null || lifeTicks > 1400) {
                vanish(serverLevel);
                return;
            }
            this.getLookControl().setLookAt(player, 30.0f, 30.0f);
            double dist = this.distanceTo(player);
            if (dist < 20.0) {
                vanish(serverLevel);
                return;
            }
            Vec3 look = player.getViewVector(1.0f).normalize();
            Vec3 toMe = this.getEyePosition().subtract(player.getEyePosition()).normalize();
            if (look.dot(toMe) > 0.965 && player.hasLineOfSight(this)) {
                stareTicks++;
                if (stareTicks >= 20) {
                    vanish(serverLevel);
                }
            } else if (stareTicks > 0) {
                stareTicks--;
            }
        } else {
            LivingEntity target = this.getTarget();
            if (target instanceof Player && alarmCooldown <= 0 && this.hasLineOfSight(target) && this.distanceTo(target) < 32.0) {
                alarmCooldown = 260;
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.8f, 0.65f);
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 2.0, this.getZ(), 18, 0.5, 0.5, 0.5, 0.05);
                AABB area = this.getBoundingBox().inflate(48.0);
                for (EnclaveWardenEntity warden : serverLevel.getEntitiesOfClass(EnclaveWardenEntity.class, area)) {
                    if (warden.getTarget() == null) warden.setTarget(target);
                }
                for (PaleRivalEntity rival : serverLevel.getEntitiesOfClass(PaleRivalEntity.class, area)) {
                    if (rival.getTarget() == null) rival.setTarget(target);
                }
            }
        }
    }

    private void vanish(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 24, 0.4, 0.9, 0.4, 0.03);
        level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.7f, 0.6f);
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("enclaveWatch", enclaveWatch);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.enclaveWatch = tag.getBoolean("enclaveWatch");
    }
}
