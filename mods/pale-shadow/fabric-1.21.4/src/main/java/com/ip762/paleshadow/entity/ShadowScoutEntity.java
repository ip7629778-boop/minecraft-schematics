package com.ip762.paleshadow.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hooded lookout stalker.
 * - Wild mode: sneaks around ~16-24 blocks away and vanishes in dark ash.
 * - Enclave Watchtower mode: carries a Bow and fires warning arrows at approaching
 *   players within 38 blocks. Once the player invades the compound perimeter (or attacks),
 *   activates full Compound PvP mode, switches to sword, and descends the watchtower stairs to fight!
 */
public class ShadowScoutEntity extends Monster implements RangedAttackMob {
    private boolean enclaveWatch = false;
    private boolean compoundInvaded = false;
    private int enclaveGen = 0;
    private BlockPos enclaveCenter = null;
    private int enclaveRadius = 26;
    private int stareTicks = 0;
    private int lifeTicks = 0;
    private int vanishRollTicks = 150;
    private int alarmCooldown = 0;
    private int warningCooldown = 0;

    public ShadowScoutEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 16;
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.08f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 4.5)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // Bow warning fire from watchtower BEFORE player breaches inside the compound
        this.goalSelector.addGoal(2, new RangedBowAttackGoal<>(this, 0.85, 28, 38.0F) {
            @Override
            public boolean canUse() {
                return enclaveWatch && !compoundInvaded && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return enclaveWatch && !compoundInvaded && super.canContinueToUse();
            }
        });
        // Descend watchtower stairs and fight in melee once player invades the compound!
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.18, true) {
            @Override
            public boolean canUse() {
                return enclaveWatch && compoundInvaded && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return enclaveWatch && compoundInvaded && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 42.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return enclaveWatch && super.canUse();
            }
        });
    }

    public void setEnclaveWatch(boolean watch, BlockPos center, int radius, int generationId) {
        this.enclaveWatch = watch;
        this.enclaveCenter = center;
        this.enclaveRadius = Math.max(14, radius);
        this.enclaveGen = generationId;
        if (watch) {
            this.setPersistenceRequired();
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        } else {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        }
    }

    public void setEnclaveWatch(boolean watch) {
        setEnclaveWatch(watch, null, 26, 0);
    }

    public void activateCompoundPvP(LivingEntity intruder) {
        if (!this.compoundInvaded) {
            this.compoundInvaded = true;
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        }
        if (intruder != null) {
            this.setTarget(intruder);
        }
    }

    public void resetCompoundAlert() {
        this.compoundInvaded = false;
        this.setTarget(null);
        if (enclaveWatch) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float pullProgress) {
        ItemStack bow = this.getMainHandItem();
        ItemStack arrowStack = new ItemStack(Items.ARROW);
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, arrowStack, pullProgress, bow);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.35) - arrow.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.hypot(dx, dz);
        arrow.shoot(dx, dy + horiz * 0.18, dz, 1.65F, 5.0F);
        this.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 0.9F / (this.getRandom().nextFloat() * 0.3F + 0.85F));
        this.level().addFreshEntity(arrow);

        if (target instanceof ServerPlayer sp && warningCooldown <= 0) {
            warningCooldown = 160;
            sp.displayClientMessage(
                    Component.literal("Warning arrow from the watchtower! Step inside the compound and every defender will engage.")
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (enclaveWatch && source.getEntity() instanceof LivingEntity attacker) {
            rallyEntireCompound(level, attacker);
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.random.nextInt(7) == 0) {
                this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.1, this.getZ(), 0, 0.015, 0);
            }
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) return;

        if (alarmCooldown > 0) alarmCooldown--;
        if (warningCooldown > 0) warningCooldown--;

        if (!enclaveWatch) {
            tickWildStalker(serverLevel);
            return;
        }

        // Auto-despawn old-generation Watchtower Scouts when a higher tier generation has risen
        if (enclaveGen > 0 && this.tickCount % 60 == 0) {
            if (com.ip762.paleshadow.state.PaleRivalState.get(serverLevel).getGeneration() > enclaveGen) {
                vanish(serverLevel);
                return;
            }
        }

        // Strict boundary rule:
        // - If player heeds warning and retreats outside boundary, stop firing & never chase outside!
        // - Only invade inside enclaveRadius (or attack) triggers watchtower descent & Compound PvP.
        if (enclaveCenter != null && !this.blockPosition().closerThan(enclaveCenter, enclaveRadius + 10.0)) {
            this.setTarget(null);
            this.getNavigation().moveTo(enclaveCenter.getX() + 0.5, enclaveCenter.getY(), enclaveCenter.getZ() + 0.5, 1.05);
            return;
        }

        Player nearest = serverLevel.getNearestPlayer(this, 44.0);
        if (nearest == null || nearest.isCreative() || nearest.isSpectator()) {
            this.setTarget(null);
            return;
        }

        boolean insideCompound = enclaveCenter != null
                ? nearest.blockPosition().closerThan(enclaveCenter, enclaveRadius)
                : this.distanceTo(nearest) < 14.0;
        boolean inWarningZone = enclaveCenter != null
                ? nearest.blockPosition().closerThan(enclaveCenter, enclaveRadius + 16.0)
                : this.distanceTo(nearest) < 34.0;

        if (insideCompound && !compoundInvaded) {
            rallyEntireCompound(serverLevel, nearest);
        } else if (!compoundInvaded) {
            if (inWarningZone && this.hasLineOfSight(nearest)) {
                this.setTarget(nearest);
                if (alarmCooldown <= 0) {
                    alarmCooldown = 240;
                    serverLevel.playSound(null, this.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.6f, 0.7f);
                }
            } else {
                // Player heeded warning and stepped back outside warning boundary — stand down!
                this.setTarget(null);
            }
        } else if (enclaveCenter != null && !nearest.blockPosition().closerThan(enclaveCenter, enclaveRadius + 14.0)) {
            this.setTarget(null);
        }
    }

    private void rallyEntireCompound(ServerLevel level, LivingEntity intruder) {
        boolean firstAlert = !this.compoundInvaded;
        this.activateCompoundPvP(intruder);

        BlockPos rallyCenter = enclaveCenter != null ? enclaveCenter : this.blockPosition();
        AABB area = new AABB(rallyCenter).inflate(enclaveRadius + 24.0);

        for (ShadowScoutEntity scout : level.getEntitiesOfClass(ShadowScoutEntity.class, area)) {
            scout.activateCompoundPvP(intruder);
        }
        for (EnclaveWardenEntity warden : level.getEntitiesOfClass(EnclaveWardenEntity.class, area)) {
            warden.activateCompoundPvP(intruder);
        }
        for (PaleRivalEntity rival : level.getEntitiesOfClass(PaleRivalEntity.class, area)) {
            rival.activateCompoundPvP(intruder);
        }

        if (firstAlert) {
            level.playSound(null, rallyCenter, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.0f, 0.65f);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 2.0, this.getZ(), 22, 0.6, 0.6, 0.6, 0.05);
            if (intruder instanceof ServerPlayer sp) {
                sp.sendSystemMessage(
                        Component.literal("[Pale Shadow] You invaded the Hollow Compound! Watchtower Scouts are descending — PvP defense active!")
                                .withStyle(ChatFormatting.GOLD)
                );
            }
        }
    }

    private void tickWildStalker(ServerLevel serverLevel) {
        lifeTicks++;
        this.setShiftKeyDown(true);
        this.setPose(Pose.CROUCHING);

        Player player = serverLevel.getNearestPlayer(this, 60.0);
        if (player == null || lifeTicks > 1000) {
            vanish(serverLevel);
            return;
        }
        this.getLookControl().setLookAt(player, 35.0f, 35.0f);
        double dist = this.distanceTo(player);

        if (dist > 24.0) {
            this.getNavigation().moveTo(player, 0.72);
        } else {
            this.getNavigation().stop();
        }

        vanishRollTicks--;
        if (vanishRollTicks <= 0 || dist < 10.0) {
            vanish(serverLevel);
            return;
        }
        Vec3 look = player.getViewVector(1.0f).normalize();
        Vec3 toMe = this.getEyePosition().subtract(player.getEyePosition()).normalize();
        if (look.dot(toMe) > 0.955 && player.hasLineOfSight(this)) {
            stareTicks++;
            if (stareTicks == 1) {
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.65f, 0.9f);
            }
            if (stareTicks >= 14) {
                vanish(serverLevel);
            }
        } else if (stareTicks > 0) {
            stareTicks--;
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
        tag.putBoolean("compoundInvaded", compoundInvaded);
        tag.putInt("enclaveGen", enclaveGen);
        tag.putInt("enclaveRadius", enclaveRadius);
        if (enclaveCenter != null) tag.putLong("enclaveCenter", enclaveCenter.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.enclaveWatch = tag.getBoolean("enclaveWatch");
        this.compoundInvaded = tag.getBoolean("compoundInvaded");
        this.enclaveGen = tag.getInt("enclaveGen");
        if (tag.contains("enclaveRadius")) this.enclaveRadius = Math.max(14, tag.getInt("enclaveRadius"));
        if (tag.contains("enclaveCenter")) this.enclaveCenter = BlockPos.of(tag.getLong("enclaveCenter"));
    }
}
