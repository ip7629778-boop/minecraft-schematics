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
import net.minecraft.world.entity.Pose;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Pale Rival — persistent dark supernatural Nemesis.
 *
 * Progression tiers:
 *   Tier 1: Wooden Sword, NO shield (fair early survival duel)
 *   Tier 2: Iron Sword + Shield + Iron Chestplate
 *   Tier 3: Diamond Sword + Shield + Diamond Armor
 *   Tier 4: Netherite Sword + Shield + Netherite Armor (until permanently banished)
 */
public class PaleRivalEntity extends Monster {
    public static final int MODE_STALKING = 0;
    public static final int MODE_HEISTING = 1;
    public static final int MODE_COMBAT = 2;
    public static final int MODE_GUARDING_ENCLAVE = 3;
    public static final int MODE_CHALLENGE = 4;   // Brief cocky skirmish, then taunts and bolts away!
    public static final int MODE_SCARE_PUNCH = 5; // 1-day Reinforce Window: 1-2 quick scare punches, then vanishes!

    private static final String[] CHALLENGE_TAUNTS = {
            "Too slow! Come find our village if you want a real fight.",
            "That all you got? Follow the ash to the Hollow!",
            "Nice swing — missed me. See you next time I raid your chests.",
            "Run back to your little base. I'll be watching."
    };

    private static final String[] SCARE_TAUNTS = {
            "Still gearing up? Hurry back to the Hollow.",
            "Look behind you...",
            "Take your day to reinforce. We'll be waiting.",
            "Did that make you jump? Come back when you're ready."
    };

    private int behaviorMode = MODE_COMBAT;
    private int rivalTier = 1;
    private int enclaveGen = 0;
    private boolean enclaveLieutenant = false; // True for the extra Pale Shadows guarding the village
    private boolean territoryLocked = false;   // True for weaker Inner Sanctum / Vault guards who NEVER leave their room
    private BlockPos enclaveCenter = null;
    private int enclaveRadius = 26;
    private BlockPos homeAnchor = null;
    private int homeRadius = 6;
    private boolean compoundPvPActive = false;
    private int scarePunchesLanded = 0;
    private int scarePunchCooldown = 0;
    private int scareLifeTicks = 0;
    private int stareTicks = 0;
    private int stalkLifeTicks = 0;
    private int flickerCooldown = 140;
    private int challengeTicks = 0;
    private int healCharges = 1;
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
        if (this.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.getNodeEvaluator().setCanPassDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 36.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 3.5)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.15);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.16, true) {
            @Override
            public boolean canUse() {
                return (behaviorMode >= MODE_COMBAT && behaviorMode != MODE_SCARE_PUNCH) && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return (behaviorMode >= MODE_COMBAT && behaviorMode != MODE_SCARE_PUNCH) && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85) {
            @Override
            public boolean canUse() {
                return behaviorMode == MODE_GUARDING_ENCLAVE && !territoryLocked && super.canUse();
            }
        });
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 40.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, Player.class, 10, true, false,
                (living, lvl) -> {
                    if (behaviorMode < MODE_COMBAT || behaviorMode == MODE_SCARE_PUNCH) return false;
                    if (territoryLocked && homeAnchor != null) {
                        return living.blockPosition().closerThan(homeAnchor, homeRadius + 3.0);
                    }
                    if (behaviorMode == MODE_GUARDING_ENCLAVE && enclaveCenter != null) {
                        // Strict boundary discipline: never push or track outside boundary unless invaded inside!
                        if (!compoundPvPActive) {
                            return living.blockPosition().closerThan(enclaveCenter, enclaveRadius);
                        }
                        return living.blockPosition().closerThan(enclaveCenter, enclaveRadius + 14.0);
                    }
                    return true;
                }
        ));
    }

    public void setEnclaveTerritory(BlockPos center, int radius, int generationId) {
        this.enclaveCenter = center;
        this.enclaveRadius = Math.max(14, radius);
        this.enclaveGen = generationId;
    }

    /**
     * Locks an Inner Sanctum / Vault Guard strictly to their treasure room
     * with slightly weaker stats so players cannot cheese the Vault with Ender Pearls.
     */
    public void configureAsVaultGuard(PaleRivalState state, BlockPos roomAnchor, int roomRadius) {
        configureFromState(state, MODE_GUARDING_ENCLAVE, true);
        this.territoryLocked = true;
        this.homeAnchor = roomAnchor;
        this.homeRadius = Math.max(4, roomRadius);
        this.enclaveGen = state.getGeneration();
        this.setCustomName(Component.literal("Vault Shadow").withStyle(ChatFormatting.DARK_GRAY));
        this.setCustomNameVisible(false);

        // Weaker than main Pale Shadows so tight indoor Vault fights stay fair
        double hp = 16.0 + (this.rivalTier * 4.0);
        if (this.getAttribute(Attributes.MAX_HEALTH) != null) {
            this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
            this.setHealth((float) hp);
        }
        if (this.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(2.5 + this.rivalTier);
        }
        this.healCharges = 0;
        this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
    }

    public void activateCompoundPvP(LivingEntity intruder) {
        this.compoundPvPActive = true;
        if (!enclaveLieutenant) this.setCustomNameVisible(true);
        if (intruder != null) {
            if (territoryLocked && homeAnchor != null && !intruder.blockPosition().closerThan(homeAnchor, homeRadius + 4.0)) {
                return; // Vault guards hold their treasure zone until player actually enters it!
            }
            this.setTarget(intruder);
        }
    }

    public void resetCompoundAlert() {
        this.compoundPvPActive = false;
        this.setTarget(null);
    }

    public int getEnclaveGen() {
        return enclaveGen;
    }

    public void configureFromState(PaleRivalState state, int mode) {
        configureFromState(state, mode, false);
    }

    public void configureFromState(PaleRivalState state, int mode, boolean lieutenant) {
        this.behaviorMode = mode;
        this.enclaveLieutenant = lieutenant;
        this.rivalTier = Math.max(1, Math.min(4, state.getTier()));
        this.healCharges = lieutenant ? Math.max(0, rivalTier - 1) : rivalTier;
        this.flickerCooldown = 100 + this.random.nextInt(140);

        if (lieutenant) {
            this.setCustomName(Component.literal("Pale Shadow").withStyle(ChatFormatting.GRAY));
            this.setCustomNameVisible(false);
        } else {
            this.setCustomName(Component.literal(state.getRivalName()).withStyle(ChatFormatting.GOLD));
            this.setCustomNameVisible(mode >= MODE_COMBAT);
        }

        // Exact 4-tier scaling: Tier 1 (Wood/No Shield) -> Tier 2 (Iron) -> Tier 3 (Diamond) -> Tier 4 (Netherite)
        double maxHp = switch (rivalTier) {
            case 1 -> lieutenant ? 24.0 : 32.0;
            case 2 -> lieutenant ? 36.0 : 50.0;
            case 3 -> lieutenant ? 52.0 : 72.0;
            default -> lieutenant ? 68.0 : 96.0;
        };
        double dmg = switch (rivalTier) {
            case 1 -> 3.0;
            case 2 -> 5.0;
            case 3 -> 7.0;
            default -> 9.0;
        };
        double armor = switch (rivalTier) {
            case 1 -> 1.0;
            case 2 -> 5.0;
            case 3 -> 9.0;
            default -> 13.0;
        };

        if (this.getAttribute(Attributes.MAX_HEALTH) != null) {
            this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHp);
            this.setHealth((float) maxHp);
        }
        if (this.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dmg);
        }
        if (this.getAttribute(Attributes.ARMOR) != null) {
            this.getAttribute(Attributes.ARMOR).setBaseValue(armor);
        }

        equipTierAndStolenGear(state, lieutenant);
        applyCombatAdaptations(state.getCombatMemory());
    }

    private void equipTierAndStolenGear(PaleRivalState state, boolean lieutenant) {
        // Clear slots cleanly before equipping
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            this.setItemSlot(slot, ItemStack.EMPTY);
        }

        // Tier 1: Wooden Sword & NO shield!
        // Tier 2: Iron Sword + Shield + Iron Chestplate
        // Tier 3: Diamond Sword + Shield + Diamond Chestplate/Boots
        // Tier 4: Netherite Sword + Shield + Netherite Chestplate/Leggings/Boots
        switch (rivalTier) {
            case 1 -> {
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
                this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case 2 -> {
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            }
            case 3 -> {
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
                this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                this.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            }
            default -> {
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
                this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
                this.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
            }
        }
        this.setDropChance(EquipmentSlot.MAINHAND, 0.08f);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.0f);
        this.setDropChance(EquipmentSlot.CHEST, 0.06f);
        this.setDropChance(EquipmentSlot.LEGS, 0.06f);
        this.setDropChance(EquipmentSlot.FEET, 0.06f);

        // Named Rival Leader flexes weapons or armor stolen directly from the player!
        if (!lieutenant) {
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
                    if (slot.isArmor()) {
                        this.setItemSlot(slot, stack.copyWithCount(1));
                        this.setDropChance(slot, 1.0f);
                    }
                }
            }
        }
    }

    private void applyCombatAdaptations(CombatMemory memory) {
        if (memory.hasFireAdaptation() && rivalTier >= 2) {
            this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0, false, true));
        }
        if (memory.hasEnvironmentAdaptation() && rivalTier >= 2) {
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

        // Ambient dark supernatural ash & faint eerie ember particles
        if (this.level().isClientSide) {
            if (this.random.nextInt(4) == 0) {
                this.level().addParticle(
                        ParticleTypes.SMOKE,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.55,
                        this.getY() + 0.3 + this.random.nextDouble() * 1.3,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.55,
                        0.0, 0.02, 0.0
                );
            }
            if (this.random.nextInt(12) == 0) {
                this.level().addParticle(
                        ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.35,
                        this.getY() + (this.isShiftKeyDown() ? 1.25 : 1.55),
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.35,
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

        // Supernatural door breach: can slip through ANY door (wooden, copper, or iron!)
        if (this.tickCount % 10 == 0 && !this.getNavigation().isDone()) {
            HeistHelper.tryBreachNearbyDoor(serverLevel, this);
        }

        // Auto-despawn old-generation enclave guards when a new stronger Tier generation has risen!
        if (enclaveGen > 0 && this.tickCount % 60 == 0) {
            PaleRivalState state = PaleRivalState.get(serverLevel);
            if (state.getGeneration() > enclaveGen) {
                vanishInAsh(serverLevel, false);
                return;
            }
        }

        // Strict territory tether for Inner Vault Guards & Compound Defenders
        if (territoryLocked && homeAnchor != null) {
            if (!this.blockPosition().closerThan(homeAnchor, homeRadius + 1.5)) {
                this.setTarget(null);
                this.getNavigation().moveTo(homeAnchor.getX() + 0.5, homeAnchor.getY(), homeAnchor.getZ() + 0.5, 1.15);
            }
        } else if (behaviorMode == MODE_GUARDING_ENCLAVE && enclaveCenter != null) {
            // Never chase players far outside the compound boundary
            if (!this.blockPosition().closerThan(enclaveCenter, enclaveRadius + 12.0)) {
                this.setTarget(null);
                this.getNavigation().moveTo(enclaveCenter.getX() + 0.5, enclaveCenter.getY(), enclaveCenter.getZ() + 0.5, 1.1);
            }
            LivingEntity curTarget = this.getTarget();
            if (curTarget != null && !curTarget.blockPosition().closerThan(enclaveCenter, enclaveRadius + 14.0)) {
                this.setTarget(null);
            }
        }

        switch (behaviorMode) {
            case MODE_STALKING -> tickCloseRangeHorrorStalking(serverLevel);
            case MODE_HEISTING -> tickHeisting(serverLevel);
            case MODE_SCARE_PUNCH -> tickScarePunch(serverLevel);
            default -> tickPvPCombat(serverLevel);
        }
    }

    /**
     * 1-day Reinforce Window horror harassment: rushes in out of nowhere,
     * lands 1 or 2 quick non-lethal mocking punches, whispers a scare line, and vanishes!
     */
    private void tickScarePunch(ServerLevel level) {
        scareLifeTicks++;
        if (scarePunchCooldown > 0) scarePunchCooldown--;

        Player player = level.getNearestPlayer(this, 48.0);
        if (player == null || scareLifeTicks > 240) {
            vanishInAsh(level, true);
            return;
        }

        this.getLookControl().setLookAt(player, 40.0f, 40.0f);
        double dist = this.distanceTo(player);

        if (dist > 2.4) {
            this.getNavigation().moveTo(player, 1.32);
        } else if (scarePunchCooldown <= 0) {
            this.swing(InteractionHand.MAIN_HAND);
            // Non-lethal scare tap (1-2 HP, never kills a low-HP player!)
            if (player.getHealth() > 3.0f) {
                player.hurtServer(level, this.damageSources().mobAttack(this), 1.5f);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0f, 1.1f);
            scarePunchesLanded++;
            scarePunchCooldown = 14;

            if (scarePunchesLanded >= (1 + this.random.nextInt(2))) {
                if (player instanceof ServerPlayer sp) {
                    String line = SCARE_TAUNTS[this.random.nextInt(SCARE_TAUNTS.length)];
                    sp.sendSystemMessage(
                            Component.literal("[" + this.getName().getString() + "] \"" + line + "\"")
                                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
                    );
                }
                vanishInAsh(level, true);
            }
        }
    }

    /**
     * Real close-range horror stalking (~14-24 blocks):
     * - Physically sneaks / crouches behind trees and corners
     * - Plays creepy low heartbeat / whisper cues
     * - Randomly vanishes in ash and reappears on another side around ~16-22 blocks
     * - Dissolves instantly if player locks eyes or rushes close
     */
    private void tickCloseRangeHorrorStalking(ServerLevel level) {
        stalkLifeTicks++;
        this.setShiftKeyDown(true);
        this.setPose(Pose.CROUCHING);

        Player nearest = level.getNearestPlayer(this, 64.0);
        if (nearest == null || stalkLifeTicks > 1200) {
            vanishInAsh(level, false);
            return;
        }

        this.getLookControl().setLookAt(nearest, 35.0f, 35.0f);
        double dist = this.distanceTo(nearest);

        // Creepy slow crouch-creep closer if player drifted past 24 blocks
        if (dist > 23.0) {
            this.getNavigation().moveTo(nearest, 0.72);
        } else {
            this.getNavigation().stop();
        }

        // Periodic eerie horror heartbeat when lurking right around ~20 blocks
        if (this.tickCount % 70 == 0 && dist < 28.0) {
            level.playSound(null, nearest.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.65f, 0.85f);
        }

        // Random horror blink-vanish & reappear on another side (15-22 blocks away)
        flickerCooldown--;
        if (flickerCooldown <= 0) {
            flickerCooldown = 110 + this.random.nextInt(150);
            if (this.random.nextInt(3) == 0) {
                // Sometimes vanishes completely after giving the player chills!
                vanishInAsh(level, true);
                return;
            } else {
                // Flicker vanish and relocate to a new lurking angle 15-22 blocks away!
                relocateStalkerAround(level, nearest);
                return;
            }
        }

        // If player rushes inside 9 blocks — either vanish OR lunge into a quick challenge fight!
        if (dist < 9.5) {
            if (this.random.nextInt(3) == 0) {
                enterChallengeSkirmish(level, nearest);
            } else {
                vanishInAsh(level, true);
            }
            return;
        }

        // If player locks eyes directly on the crouching stalker for ~0.8s -> creepy chime + vanish!
        if (isPlayerStaringAtMe(nearest) && dist < 36.0) {
            stareTicks++;
            if (stareTicks == 1) {
                level.playSound(null, nearest.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSE, SoundSource.HOSTILE, 0.85f, 0.65f);
            }
            if (stareTicks >= 15) {
                vanishInAsh(level, true);
            }
        } else if (stareTicks > 0) {
            stareTicks--;
        }
    }

    private void relocateStalkerAround(ServerLevel level, Player target) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 0.9, this.getZ(), 20, 0.35, 0.7, 0.35, 0.02);
        for (int attempt = 0; attempt < 12; attempt++) {
            // Bias behind or to the flank of the player's gaze so they spot it when turning!
            Vec3 look = target.getViewVector(1.0f);
            double behindYaw = Math.atan2(look.z, look.x) + Math.PI + (this.random.nextDouble() - 0.5) * 2.1;
            double dist = 15.0 + this.random.nextDouble() * 8.0;
            int x = target.blockPosition().getX() + (int) Math.round(Math.cos(behindYaw) * dist);
            int z = target.blockPosition().getZ() + (int) Math.round(Math.sin(behindYaw) * dist);
            if (!level.isLoaded(new BlockPos(x, target.blockPosition().getY(), z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos dest = new BlockPos(x, y, z);
            if (y > level.getMinY() + 4 && !level.getBlockState(dest.below()).liquid()) {
                this.teleportTo(x + 0.5, y, z + 0.5);
                level.sendParticles(ParticleTypes.SMOKE, x + 0.5, y + 0.9, z + 0.5, 14, 0.3, 0.6, 0.3, 0.02);
                level.playSound(null, dest, SoundEvents.SCULK_CLICKING, SoundSource.HOSTILE, 0.55f, 0.6f);
                return;
            }
        }
    }

    private void enterChallengeSkirmish(ServerLevel level, Player player) {
        this.setShiftKeyDown(false);
        this.setPose(Pose.STANDING);
        this.behaviorMode = MODE_CHALLENGE;
        this.challengeTicks = 0;
        this.setTarget(player);
        this.setCustomNameVisible(true);
        level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 0.85f, 0.65f);
        if (player instanceof ServerPlayer sp) {
            sp.sendSystemMessage(
                    Component.literal("[" + this.getName().getString() + "] \"Caught me lurking? Show me what you've got!\"")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC)
            );
        }
    }

    private void tickHeisting(ServerLevel level) {
        stalkLifeTicks++;
        this.setShiftKeyDown(true);
        this.setPose(Pose.CROUCHING);

        if (stalkLifeTicks > 1600) {
            vanishInAsh(level, false);
            return;
        }

        // Snatch valuable dropped items on the ground while sneaking through the area!
        HeistHelper.snatchNearbyDroppedItems(level, this, 10.0);

        Player nearest = level.getNearestPlayer(this, 18.0);
        if (nearest != null && this.hasLineOfSight(nearest) && this.distanceTo(nearest) < 12.0) {
            // Caught red-handed! Sometimes fight as a brief challenge then taunt & flee!
            if (this.random.nextBoolean()) {
                enterChallengeSkirmish(level, nearest);
            } else {
                this.setShiftKeyDown(false);
                this.setPose(Pose.STANDING);
                this.behaviorMode = MODE_COMBAT;
                this.setTarget(nearest);
                this.setCustomNameVisible(true);
                level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 0.9f, 0.65f);
            }
            return;
        }

        if (heistTargetPos == null) {
            heistTargetPos = HeistHelper.findNearbyLootTarget(level, this.blockPosition(), 26);
            if (heistTargetPos == null) {
                vanishInAsh(level, false);
                return;
            }
        }

        double distSq = this.blockPosition().distSqr(heistTargetPos);
        if (distSq <= 6.25) {
            HeistHelper.attemptHeistAt(level, this, heistTargetPos, Math.min(3, 1 + rivalTier));
            vanishInAsh(level, false);
        } else {
            this.getNavigation().moveTo(
                    heistTargetPos.getX() + 0.5,
                    heistTargetPos.getY(),
                    heistTargetPos.getZ() + 0.5,
                    1.06
            );
        }
    }

    private void tickPvPCombat(ServerLevel level) {
        if (this.isShiftKeyDown()) {
            this.setShiftKeyDown(false);
            this.setPose(Pose.STANDING);
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) return;

        PaleRivalState state = PaleRivalState.get(level);
        CombatMemory memory = state.getCombatMemory();
        double dist = this.distanceTo(target);

        // Challenge skirmish: fight briefly (~10-14s or until <62% HP), then taunt and bolt away!
        if (this.behaviorMode == MODE_CHALLENGE) {
            challengeTicks++;
            if ((challengeTicks > 240 || this.getHealth() < this.getMaxHealth() * 0.62f)
                    && !state.isInsideEnderSnare(this.blockPosition(), level.getGameTime())) {
                if (target instanceof ServerPlayer sp) {
                    String line = CHALLENGE_TAUNTS[this.random.nextInt(CHALLENGE_TAUNTS.length)];
                    sp.sendSystemMessage(
                            Component.literal("[" + state.getRivalName() + "] \"" + line + "\"")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC)
                    );
                }
                vanishInAsh(level, true);
                return;
            }
        }

        // 1. Tactical Shield Blocking (Tier 2+ ONLY — Tier 1 has NO shield!)
        if (rivalTier >= 2 && this.getOffhandItem().is(Items.SHIELD) && !this.isUsingItem()) {
            boolean targetAimingRanged = target.isUsingItem()
                    && (target.getUseItem().getItem() instanceof BowItem || target.getUseItem().getItem() instanceof CrossbowItem);
            if (targetAimingRanged || (dist < 4.5 && target.swinging && this.random.nextInt(4) == 0)) {
                this.startUsingItem(InteractionHand.OFF_HAND);
                shieldHoldTicks = targetAimingRanged ? 30 : 14;
            }
        }

        // 2. Player-like lateral strafing inside melee range
        if (dist > 2.2 && dist < 8.5) {
            if (strafeFlipCooldown <= 0) {
                strafeDir = -strafeDir;
                strafeFlipCooldown = 24 + this.random.nextInt(32);
            }
            this.getMoveControl().strafe(dist < 3.4 ? -0.35f : 0.45f, strafeDir * 0.65f);
            this.lookAt(target, 30.0f, 30.0f);
        }

        // 3. Drink Healing Potion behind cover when below 45% HP
        if (this.getHealth() < this.getMaxHealth() * 0.45f && healCharges > 0 && healCooldown <= 0) {
            healCharges--;
            healCooldown = 150;
            this.heal(6.0f + rivalTier * 2.5f);
            this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 70, 0));
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_DRINK.value(), SoundSource.HOSTILE, 1.0f, 0.9f);
            level.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.6, this.getZ(), 5, 0.35, 0.35, 0.35, 0.05);
        }

        // 4. Smoke-Bomb Evade (Tier 2+ or melee-adapted)
        if ((memory.hasMeleeAdaptation() || rivalTier >= 3) && dist < 4.2 && this.getHealth() < this.getMaxHealth() * 0.65f && smokeCooldown <= 0) {
            smokeCooldown = 220;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.8, this.getZ(), 26, 1.2, 0.8, 1.2, 0.04);
            level.playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.9f, 0.7f);
            if (target instanceof ServerPlayer sp) {
                sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0));
            }
            Vec3 away = this.position().subtract(target.position()).normalize().scale(0.8);
            this.setDeltaMovement(away.x, 0.36, away.z);
        }

        // 5. Ender Pearl Flank (Tier 2+ or ranged-adapted; Vault guards stay inside their room!)
        if (!territoryLocked && (memory.hasRangedAdaptation() || (rivalTier >= 2 && dist > 15.0)) && dist < 40.0 && pearlCooldown <= 0
                && !state.isInsideEnderSnare(this.blockPosition(), level.getGameTime())) {
            pearlCooldown = 190;
            Vec3 side = target.position().add((this.random.nextDouble() - 0.5) * 4.0, 0.2, (this.random.nextDouble() - 0.5) * 4.0);
            level.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 18, 0.4, 0.8, 0.4, 0.15);
            this.teleportTo(side.x, side.y, side.z);
            level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0f, 0.85f);
            level.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 18, 0.4, 0.8, 0.4, 0.15);
        }

        // 6. Low-HP Tactical Retreat (<20% HP, named Rival only in open ambushes, blocked by Ender Snare!)
        if (!enclaveLieutenant && !escaped && this.behaviorMode == MODE_COMBAT && this.getHealth() < this.getMaxHealth() * 0.20f && pearlCooldown <= 50) {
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
        return dot > 1.0 - (0.055 / Math.max(1.0, dist * 0.07)) && player.hasLineOfSight(this);
    }

    private void vanishInAsh(ServerLevel level, boolean dramatic) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 34, 0.5, 1.0, 0.5, 0.04);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.1, this.getZ(), 18, 0.4, 0.8, 0.4, 0.03);
        if (dramatic) {
            level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.95f, 0.55f);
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

        if (this.behaviorMode == MODE_GUARDING_ENCLAVE && source.getEntity() instanceof LivingEntity attacker) {
            this.compoundPvPActive = true;
            BlockPos center = enclaveCenter != null ? enclaveCenter : this.blockPosition();
            net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(center).inflate(enclaveRadius + 24.0);
            for (ShadowScoutEntity scout : level.getEntitiesOfClass(ShadowScoutEntity.class, area)) {
                scout.activateCompoundPvP(attacker);
            }
            for (EnclaveWardenEntity warden : level.getEntitiesOfClass(EnclaveWardenEntity.class, area)) {
                warden.activateCompoundPvP(attacker);
            }
            for (PaleRivalEntity ally : level.getEntitiesOfClass(PaleRivalEntity.class, area)) {
                ally.activateCompoundPvP(attacker);
            }
        }

        if (this.behaviorMode < MODE_COMBAT && source.getEntity() instanceof LivingEntity attacker) {
            this.setShiftKeyDown(false);
            this.setPose(Pose.STANDING);
            this.behaviorMode = MODE_COMBAT;
            this.setTarget(attacker);
            if (!enclaveLieutenant) this.setCustomNameVisible(true);
        }

        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (this.level() instanceof ServerLevel serverLevel) {
            if (enclaveLieutenant) {
                // Pale Shadow village guards drop smaller trophy spoils
                this.spawnAtLocation(serverLevel, new ItemStack(Items.ENDER_PEARL, 1 + this.random.nextInt(2)));
                if (rivalTier >= 2) {
                    this.spawnAtLocation(serverLevel, new ItemStack(Items.DIAMOND, 1));
                }
                if (this.random.nextInt(3) == 0) {
                    this.spawnAtLocation(serverLevel, new ItemStack(ModItems.ENDER_SNARE, 1));
                }
                return;
            }

            PaleRivalState state = PaleRivalState.get(serverLevel);

            // Guaranteed Trophy + Directional Calling Card
            this.spawnAtLocation(serverLevel, new ItemStack(ModItems.PALE_MASK));
            this.spawnAtLocation(serverLevel, HeistHelper.createCallingCard(state, this.blockPosition(), state.getEnclavePos(), this.random.nextInt(7)));

            // Special Tiered Boss Loot Drops!
            dropSpecialBossLoot(serverLevel);

            String fallenName = state.getRivalName();
            String nextGear = switch (Math.min(4, rivalTier + 1)) {
                case 2 -> "Iron";
                case 3 -> "Diamond";
                default -> "Netherite";
            };
            state.recordRivalDefeated(serverLevel.getGameTime(), this.random);

            for (ServerPlayer player : serverLevel.players()) {
                if (player.blockPosition().closerThan(this.blockPosition(), 128.0)) {
                    player.sendSystemMessage(
                            Component.literal("[Pale Shadow] " + fallenName + " (Tier " + rivalTier + " "
                                    + state.getTierMaterialName() + ") has fallen! You have 3–4 days to loot this base and gear up "
                                    + "before a stronger " + nextGear + "-tier Rival rises elsewhere (unless permanently banished).")
                                    .withStyle(ChatFormatting.GOLD)
                    );
                }
            }
        }
    }

    private void dropSpecialBossLoot(ServerLevel level) {
        switch (rivalTier) {
            case 1 -> {
                this.spawnAtLocation(level, new ItemStack(Items.IRON_INGOT, 3 + this.random.nextInt(3)));
                this.spawnAtLocation(level, new ItemStack(Items.ENDER_PEARL, 2));
                this.spawnAtLocation(level, new ItemStack(Items.GOLDEN_APPLE, 1));
                this.spawnAtLocation(level, new ItemStack(ModItems.WARD_LOCK, 1));
            }
            case 2 -> {
                this.spawnAtLocation(level, new ItemStack(Items.DIAMOND, 2 + this.random.nextInt(2)));
                this.spawnAtLocation(level, new ItemStack(Items.ENDER_PEARL, 4));
                this.spawnAtLocation(level, new ItemStack(Items.GOLDEN_APPLE, 2));
                this.spawnAtLocation(level, new ItemStack(ModItems.ENDER_SNARE, 1));
                this.spawnAtLocation(level, new ItemStack(Items.AMETHYST_SHARD, 4));
            }
            case 3 -> {
                this.spawnAtLocation(level, new ItemStack(Items.DIAMOND, 4 + this.random.nextInt(3)));
                this.spawnAtLocation(level, new ItemStack(Items.NETHERITE_SCRAP, 1 + this.random.nextInt(2)));
                this.spawnAtLocation(level, new ItemStack(Items.GOLDEN_APPLE, 2));
                this.spawnAtLocation(level, new ItemStack(Items.ECHO_SHARD, 2));
                this.spawnAtLocation(level, new ItemStack(Items.TOTEM_OF_UNDYING, 1));
                this.spawnAtLocation(level, new ItemStack(ModItems.ENDER_SNARE, 2));
            }
            default -> {
                this.spawnAtLocation(level, new ItemStack(Items.NETHERITE_INGOT, 1));
                this.spawnAtLocation(level, new ItemStack(Items.DIAMOND, 6 + this.random.nextInt(3)));
                this.spawnAtLocation(level, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
                this.spawnAtLocation(level, new ItemStack(Items.TOTEM_OF_UNDYING, 1));
                this.spawnAtLocation(level, new ItemStack(Items.ECHO_SHARD, 4));
                this.spawnAtLocation(level, new ItemStack(ModItems.ENDER_SNARE, 2));
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("behaviorMode", behaviorMode);
        tag.putInt("rivalTier", rivalTier);
        tag.putInt("enclaveGen", enclaveGen);
        tag.putBoolean("enclaveLieutenant", enclaveLieutenant);
        tag.putBoolean("territoryLocked", territoryLocked);
        tag.putBoolean("compoundPvPActive", compoundPvPActive);
        tag.putInt("enclaveRadius", enclaveRadius);
        tag.putInt("homeRadius", homeRadius);
        tag.putInt("healCharges", healCharges);
        if (enclaveCenter != null) tag.putLong("enclaveCenter", enclaveCenter.asLong());
        if (homeAnchor != null) tag.putLong("homeAnchor", homeAnchor.asLong());
        if (heistTargetPos != null) tag.putLong("heistTargetPos", heistTargetPos.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.behaviorMode = tag.getInt("behaviorMode");
        this.rivalTier = Math.max(1, Math.min(4, tag.getInt("rivalTier")));
        this.enclaveGen = tag.getInt("enclaveGen");
        this.enclaveLieutenant = tag.getBoolean("enclaveLieutenant");
        this.territoryLocked = tag.getBoolean("territoryLocked");
        this.compoundPvPActive = tag.getBoolean("compoundPvPActive");
        if (tag.contains("enclaveRadius")) this.enclaveRadius = Math.max(14, tag.getInt("enclaveRadius"));
        if (tag.contains("homeRadius")) this.homeRadius = Math.max(4, tag.getInt("homeRadius"));
        this.healCharges = tag.getInt("healCharges");
        if (tag.contains("enclaveCenter")) this.enclaveCenter = BlockPos.of(tag.getLong("enclaveCenter"));
        if (tag.contains("homeAnchor")) this.homeAnchor = BlockPos.of(tag.getLong("homeAnchor"));
        if (tag.contains("heistTargetPos")) this.heistTargetPos = BlockPos.of(tag.getLong("heistTargetPos"));
    }
}
