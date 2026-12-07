package com.greatone.mod.entity;

import com.greatone.mod.data.GreatData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * อยากยิ่งใหญ่ - แกะขนเทาสัตว์เลี้ยง เดินตามเจ้าของ ลูบหัวได้ ช่วยสู้กับศัตรูที่ทำร้ายเจ้าของ
 */
public class GreatSheepEntity extends TamableAnimal {
    public static final Component NAME = Component.literal("§6§l✦ §e§lอยากยิ่งใหญ่ §6§l✦");

    public GreatSheepEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.setCustomName(NAME);          // เห็นชื่อเมื่อเล็งไปที่มัน (เหมือน name tag)
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3D, true));
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.15D, 5.0F, 2.0F, false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.WHEAT) || held.is(Items.APPLE) || held.is(Items.GOLDEN_CARROT)) {
            this.heal(8.0F);
            if (!player.getAbilities().instabuild) held.shrink(1);
        } else {
            this.heal(2.0F); // ลูบหัว
        }
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.4, getZ(), 6, 0.4, 0.3, 0.4, 0.02);
        }
        this.playSound(SoundEvents.SHEEP_AMBIENT, 1.0F, 1.3F);
        player.displayClientMessage(Component.literal("§7(แกะส่งเสียงเบะๆ อย่างมีความสุข...)"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount == 5 && getServer() != null) {
            GreatData d = GreatData.get(getServer());
            // มีแกะได้แค่ตัวเดียวต่อโลก: ตัวซ้ำ/ตัวเก่าจะหายไปเอง
            if (d.sheep != null && !d.sheep.equals(getUUID())) discard();
        }
        if (level() instanceof ServerLevel sl && tickCount % 15 == 0) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.6, getZ(), 1, 0.3, 0.1, 0.3, 0.005);
        }
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SHEEP_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.SHEEP_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SHEEP_DEATH; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { this.playSound(SoundEvents.SHEEP_STEP, 0.15F, 1.0F); }
}
