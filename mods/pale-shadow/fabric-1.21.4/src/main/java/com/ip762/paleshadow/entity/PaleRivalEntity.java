package com.ip762.paleshadow.entity;

import com.ip762.paleshadow.director.HeistHelper;
import com.ip762.paleshadow.registry.ModItems;
import com.ip762.paleshadow.state.CombatMemory;
import com.ip762.paleshadow.state.PaleRivalState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Pale Rival — persistent dark supernatural Nemesis with stalking horror AI,
 * fair chest heists, adaptive combat counters, and player-like PvP tactics.
 */
public class PaleRivalEntity extends Monster {
    public static final int MODE_STALKING = 0;
    public static final int MODE_HEISTING = 1;
    public static final int MODE_COMBAT = 2;
    public static final int MODE_GUARDING_ENCLAVE = 3;

    private int behaviorMode = MODE_COMBAT;
    private int rivalTier = 1;
    private int stareTicks = 0;
    private int stalkLifeTicks = 0;
    private int healCharges = 2;
    private int healCooldown = 0;
    private int pearlCooldown = 0;
    private int smokeCooldown = 0;
    private int strafeFlipCooldown = 0;
    private int strafeDir = 1;
    private int shieldHoldTicks = 0;
    private BlockPos heistTargetPos = null;
    private boolean escaped = false;

    public PaleRivalEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 45;
        this.setPersistenceRequired();
        this.getNavigation().setCanFloat(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 70.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.25);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.18, true) {
            @Override
            public boolean canUse() {
                return behaviorMode >= MODE_COMBAT && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return behaviorMode >= MODE_COMBAT && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85) {
            @Override
            public boolean canUse() {
                return behaviorMode == MODE_GUARDING_ENCLAVE && super.canUse();
            }
        });
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 48.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return behaviorMode >= MODE_COMBAT && super.canUse();
            }
        });
    }

    public void configureFromState(PaleRivalState state, int mode) {
        this.behaviorMode = mode;
        this.rivalTier = Math.max(1, Math.min(3, state.getTier()));
        this.healCharges = 1 + this.rivalTier;
        this.setCustomName(Component.literal(state.getRivalName()).withStyle(ChatFormatting.GOLD));
        this.setCustomNameVisible(mode >= MODE_COMBAT);

        double maxHp = 60.0 + (this.rivalTier * 20.0);
        if (this.getAttribute(Attributes.MAX_HEALTH) != null) {
            this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHp);
            this.setHealth((float) maxHp);
        }
        if (this.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6.0 + this.rivalTier * 1.5);
        }
        if (this.getAttribute(Attributes.ARMOR) != null) {
            this.getAttribute(Attributes.ARMOR).setBaseValue(6.0 + this.rivalTier * 3.0);
        }

        equipTierAndStolenGear(state);
        applyCombatAdaptations(state.getCombatMemory());
    }

    private void equipTierAndStolenGear(PaleRivalState state) {
        ItemStack defaultWeapon = switch (rivalTier) {
            case 3 -> new ItemStack(Items.NETHERITE_SWORD);
            case 2 -> new ItemStack(Items.DIAMOND_SWORD);
            default -> new ItemStack(Items.IRON_SWORD);
        };
        this.setItemSlot(EquipmentSlot.MAINHAND, defaultWeapon);
        this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.08f);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.0f);

        // Equip weapons or armor stolen from the player so you literally fight your own loot!
        List<ItemStack> vault = state.getStolenVault();
        for (ItemStack stack : vault) {
            if (stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem) {
                this.setItemSlot(EquipmentSlot.MAINHAND, stack.copyWithCount(1));
                this.setDropChance(EquipmentSlot.MAINHAND, 1.0f);
                break;
            }
        }
        for (ItemStack stack : vault) {
            if (stack.getItem() instanceof ArmorItem) {
                EquipmentSlot slot = this.getEquipmentSlotForItem(stack);
                if (slot.isArmor() && this.getItemBySlot(slot).isEmpty()) {
                    this.setItemSlot(slot, stack.copyWithCount(1));
                    this.setDropChance(slot, 1.0f);
                }
            }
        }
    }

    private void applyCombatAdaptations(CombatMemory memory) {
        if (memory.hasFireAdaptation()) {
            this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0, false, true));
        }
        if (memory.hasEnvironmentAdaptation()) {
            this.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 6000, 0, false, false));
        }
    }

    public void setHeistTargetPos(BlockPos pos) {
        this.heistTargetPos = pos;
    }

    public int getBehaviorMode() {
        return behaviorMode;
    }

    @Override
    public void tick() {
        super.tick();

        // Ambient dark supernatural ash & pale ember particles
        if (this.level().isClientSide) {
            if (this.random.nextInt(4) == 0) {
                this.level().addParticle(
                        ParticleTypes.SMOKE,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.6,
                        this.getY() + 0.3 + this.random.nextDouble() * 1.4,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.6,
                        0.0, 0.02, 0.0
                );
            }
            if (this.random.nextInt(14) == 0) {
                this.level().addParticle(
                        ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.4,
                        this.getY() + 1.55,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.4,
                        0.0, 0.01, 0.0
                );
            }
            return;
        }

        if (!(this.level() instanceof ServerLevel serverLevel)) return;

        if (healCooldown > 0) healCooldown--;
        if (pearlCooldown > 0) pearlCooldown--;
        if (smokeCooldown > 0) smokeCooldown--;
        if (strafeFlipCooldown > 0) strafeFlipCooldown--;

        if (shieldHoldTicks > 0) {
            shieldHoldTicks--;
            if (shieldHoldTicks == 0 && this.isUsingItem()) {
                this.stopUsingItem();
            }
        }

        switch (behaviorMode) {
            case MODE_STALKING -> tickStalking(serverLevel);
            case MODE_HEISTING -> tickHeisting(serverLevel);
            default -> tickPvPCombat(serverLevel);
        }
    }

    private void tickStalking(ServerLevel level) {
        stalkLifeTicks++;
        Player nearest = level.getNearestPlayer(this, 96.0);
        if (nearest == null || stalkLifeTicks > 1800) {
            vanishInAsh(level, false);
            return;
        }

        this.getLookControl().setLookAt(nearest, 30.0f, 30.0f);
        double dist = this.distanceTo(nearest);

        if (dist < 22.0) {
            // Player rushed the stalker — vanish dramatically!
            vanishInAsh(level, true);
            return;
        }

        if (isPlayerStaringAtMe(nearest) && dist < 72.0) {
            stareTicks++;
            if (stareTicks == 1) {
                level.playSound(null, nearest.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSE, SoundSource.HOSTILE, 0.7f, 0.7f);
            }
            if (stareTicks >= 22) {
                vanishInAsh(level, true);
            }
        } else if (stareTicks > 0) {
            stareTicks--;
        }
    }

    private void tickHeisting(ServerLevel level) {
        stalkLifeTicks++;
        if (stalkLifeTicks > 1600) {
            vanishInAsh(level, false);
            return;
        }

        Player nearest = level.getNearestPlayer(this, 20.0);
        if (nearest != null && this.hasLineOfSight(nearest) && this.distanceTo(nearest) < 12.0) {
            // Caught red-handed! Switch into PvP defense or escape
            this.behaviorMode = MODE_COMBAT;
            this.setTarget(nearest);
            this.setCustomNameVisible(true);
            level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 0.9f, 0.65f);
            return;
        }

        if (heistTargetPos == null) {
            heistTargetPos = HeistHelper.findNearbyLootTarget(level, this.blockPosition(), 24);
            if (heistTargetPos == null) {
                vanishInAsh(level, false);
                return;
            }
        }

        double distSq = this.blockPosition().distSqr(heistTargetPos);
        if (distSq <= 6.25) {
            HeistHelper.attemptHeistAt(level, this, heistTargetPos, 1 + rivalTier);
            vanishInAsh(level, false);
        } else {
            this.getNavigation().moveTo(
                    heistTargetPos.getX() + 0.5,
                    heistTargetPos.getY(),
                    heistTargetPos.getZ() + 0.5,
                    1.08
            );
        }
    }

    private void tickPvPCombat(ServerLevel level) {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) return;

        PaleRivalState state = PaleRivalState.get(level);
        CombatMemory memory = state.getCombatMemory();
        double dist = this.distanceTo(target);

        // 1. Tactical Shield Blocking vs Bows/Crossbows or close melee swings
        if (this.getOffhandItem().is(Items.SHIELD) && !this.isUsingItem()) {
            boolean targetAimingRanged = target.isUsingItem()
                    && (target.getUseItem().getItem() instanceof BowItem || target.getUseItem().getItem() instanceof CrossbowItem);
            if (targetAimingRanged || (dist < 4.5 && target.swinging && this.random.nextInt(4) == 0)) {
                this.startUsingItem(InteractionHand.OFF_HAND);
                shieldHoldTicks = targetAimingRanged ? 32 : 16;
            }
        }

        // 2. Player-like lateral strafing inside melee range
        if (dist > 2.2 && dist < 8.5) {
            if (strafeFlipCooldown <= 0) {
                strafeDir = -strafeDir;
                strafeFlipCooldown = 25 + this.random.nextInt(35);
            }
            this.getMoveControl().strafe(dist < 3.4 ? -0.35f : 0.45f, strafeDir * 0.65f);
            this.lookAt(target, 30.0f, 30.0f);
        }

        // 3. Drink Healing Potion behind cover when below 48% HP
        if (this.getHealth() < this.getMaxHealth() * 0.48f && healCharges > 0 && healCooldown <= 0) {
            healCharges--;
            healCooldown = 140;
            this.heal(10.0f + rivalTier * 2.0f);
            this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_DRINK.value(), SoundSource.HOSTILE, 1.0f, 0.9f);
            level.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.6, this.getZ(), 6, 0.35, 0.35, 0.35, 0.05);
        }

        // 4. Smoke-Bomb Evade if player is overwhelming in close melee (or adapted to melee)
        if ((memory.hasMeleeAdaptation() || rivalTier >= 2) && dist < 4.2 && this.getHealth() < this.getMaxHealth() * 0.65f && smokeCooldown <= 0) {
            smokeCooldown = 220;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.8, this.getZ(), 28, 1.2, 0.8, 1.2, 0.04);
            level.playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.9f, 0.7f);
            if (target instanceof ServerPlayer sp) {
                sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 45, 0));
            }
            Vec3 away = this.position().subtract(target.position()).normalize().scale(0.85);
            this.setDeltaMovement(away.x, 0.38, away.z);
        }

        // 5. Ender Pearl Flank when player tries to kite at range
        if ((memory.hasRangedAdaptation() || dist > 15.0) && dist < 42.0 && pearlCooldown <= 0 && !state.isInsideEnderSnare(this.blockPosition(), level.getGameTime())) {
            pearlCooldown = 180;
            Vec3 side = target.position().add((this.random.nextDouble() - 0.5) * 4.0, 0.2, (this.random.nextDouble() - 0.5) * 4.0);
            level.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.4, 0.8, 0.4, 0.15);
            this.teleportTo(side.x, side.y, side.z);
            level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0f, 0.85f);
            level.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.4, 0.8, 0.4, 0.15);
        }

        // 6. Low-HP Tactical Retreat (<22% HP) — blocked if player deployed an Ender Snare!
        if (!escaped && this.behaviorMode == MODE_COMBAT && this.getHealth() < this.getMaxHealth() * 0.22f && pearlCooldown <= 60) {
            if (state.isInsideEnderSnare(this.blockPosition(), level.getGameTime())) {
                if (target instanceof ServerPlayer sp && this.tickCount % 40 == 0) {
                    sp.displayClientMessage(Component.literal("Your Ender Snare blocks the Pale Rival's escape!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
            } else {
                escaped = true;
                if (target instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.literal("[" + state.getRivalName() + "] \"Not today... I remember how you fight.\"").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                }
                vanishInAsh(level, true);
            }
        }
    }

    private boolean isPlayerStaringAtMe(Player player) {
        Vec3 look = player.getViewVector(1.0F).normalize();
        Vec3 toMe = new Vec3(this.getX() - player.getX(), this.getEyeY() - player.getEyeY(), this.getZ() - player.getZ());
        double dist = toMe.length();
        if (dist < 0.01) return true;
        double dot = look.dot(toMe.normalize());
        return dot > 1.0 - (0.045 / Math.max(1.0, dist * 0.08)) && player.hasLineOfSight(this);
    }

    private void vanishInAsh(ServerLevel level, boolean dramatic) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 35, 0.5, 1.0, 0.5, 0.04);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.1, this.getZ(), 18, 0.4, 0.8, 0.4, 0.03);
        if (dramatic) {
            level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0f, 0.55f);
        }
        PaleRivalState state = PaleRivalState.get(level);
        if (this.getUUID().equals(state.getActiveRivalUuid())) {
            state.setActiveRivalUuid(null);
        }
        this.discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        PaleRivalState state = PaleRivalState.get(level);
        // Record player combat pattern for Nemesis adaptive learning
        if (source.is(DamageTypeTags.IS_FIRE)) {
            state.getCombatMemory().recordDamage("fire", amount);
            state.setDirty();
        } else if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            state.getCombatMemory().recordDamage("ranged", amount);
            state.setDirty();
        } else if (source.getEntity() instanceof Player) {
            state.getCombatMemory().recordDamage("melee", amount);
            state.setDirty();
        } else {
            state.getCombatMemory().recordDamage("env", amount);
            state.setDirty();
        }

        // If hit while stalking or heisting, snap straight into smart PvP mode
        if (this.behaviorMode < MODE_COMBAT && source.getEntity() instanceof LivingEntity attacker) {
            this.behaviorMode = MODE_COMBAT;
            this.setTarget(attacker);
            this.setCustomNameVisible(true);
        }

        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (this.level() instanceof ServerLevel serverLevel) {
            PaleRivalState state = PaleRivalState.get(serverLevel);
            // Always drop the Pale Mask trophy & a fresh Calling Card pointing to the Enclave
            this.spawnAtLocation(serverLevel, new ItemStack(ModItems.PALE_MASK));
            this.spawnAtLocation(serverLevel, HeistHelper.createCallingCard(state, this.blockPosition(), state.getEnclavePos(), this.random.nextInt(5)));

            state.recordRivalDefeated(serverLevel.getGameTime(), this.random);
            for (ServerPlayer player : serverLevel.players()) {
                if (player.blockPosition().closerThan(this.blockPosition(), 128.0)) {
                    player.sendSystemMessage(
                            Component.literal("[Pale Shadow] " + state.getRivalName()
                                    + " has fallen — claim their Pale Mask and raid the Hollow Enclave Vault. A stronger rival will rise in 2 days unless banished.")
                                    .withStyle(ChatFormatting.GOLD)
                    );
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("behaviorMode", behaviorMode);
        tag.putInt("rivalTier", rivalTier);
        tag.putInt("healCharges", healCharges);
        if (heistTargetPos != null) tag.putLong("heistTargetPos", heistTargetPos.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.behaviorMode = tag.getInt("behaviorMode");
        this.rivalTier = Math.max(1, tag.getInt("rivalTier"));
        this.healCharges = tag.getInt("healCharges");
        if (tag.contains("heistTargetPos")) this.heistTargetPos = BlockPos.of(tag.getLong("heistTargetPos"));
    }
}
