package com.ip762.paleshadow.entity;

import com.ip762.paleshadow.director.HeistHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Nimble hooded stealth raider serving the Hollow Enclave.
 * Sneaks toward unlocked base chests, triggers Decoy Traps if fooled,
 * and bolts away in a puff of smoke if spotted by the player.
 */
public class NightPilfererEntity extends Monster {
    private BlockPos heistTargetPos = null;
    private boolean enclaveResident = false;
    private boolean coordinatedHeist = false; // True when Pale Rival is distracting the player!
    private int enclaveGen = 0;
    private int lifeTicks = 0;

    public NightPilfererEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 12;
        this.getNavigation().setCanFloat(true);
        if (this.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.getNodeEvaluator().setCanPassDoors(true);
        }
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.05f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 3.5)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 12.0f, 1.25, 1.45) {
            @Override
            public boolean canUse() {
                return !coordinatedHeist && super.canUse();
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
    }

    public void setHeistTarget(BlockPos pos) {
        setHeistTarget(pos, false);
    }

    public void setHeistTarget(BlockPos pos, boolean coordinated) {
        this.heistTargetPos = pos;
        this.coordinatedHeist = coordinated;
        this.enclaveResident = false;
    }

    public void setEnclaveResident(boolean resident, int generationId) {
        this.enclaveResident = resident;
        this.enclaveGen = generationId;
        if (resident) {
            this.setPersistenceRequired();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || !(this.level() instanceof ServerLevel serverLevel)) return;
        if (enclaveResident) {
            if (enclaveGen > 0 && this.tickCount % 60 == 0
                    && com.ip762.paleshadow.state.PaleRivalState.get(serverLevel).getGeneration() > enclaveGen) {
                vanish(serverLevel);
            }
            return;
        }

        lifeTicks++;
        if (lifeTicks > 1400) {
            vanish(serverLevel);
            return;
        }

        HeistHelper.snatchNearbyDroppedItems(serverLevel, this, 10.0);

        // Supernatural door breach: can slip through ANY door (wood, copper, or iron!)
        if (this.tickCount % 8 == 0) {
            HeistHelper.tryBreachNearbyDoor(serverLevel, this);
        }

        if (heistTargetPos == null) {
            heistTargetPos = HeistHelper.findNearbyLootTarget(serverLevel, this.blockPosition(), 20);
            if (heistTargetPos == null) {
                vanish(serverLevel);
                return;
            }
        }

        if (this.blockPosition().distSqr(heistTargetPos) <= 6.25) {
            HeistHelper.attemptHeistAt(serverLevel, this, heistTargetPos, 2);
            vanish(serverLevel);
        } else {
            this.getNavigation().moveTo(
                    heistTargetPos.getX() + 0.5,
                    heistTargetPos.getY(),
                    heistTargetPos.getZ() + 0.5,
                    1.15
            );
        }
    }

    private void vanish(ServerLevel level) {
        level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.8, this.getZ(), 18, 0.4, 0.6, 0.4, 0.03);
        level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6f, 0.9f);
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("enclaveResident", enclaveResident);
        if (heistTargetPos != null) tag.putLong("heistTargetPos", heistTargetPos.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.enclaveResident = tag.getBoolean("enclaveResident");
        if (tag.contains("heistTargetPos")) this.heistTargetPos = BlockPos.of(tag.getLong("heistTargetPos"));
    }
}
