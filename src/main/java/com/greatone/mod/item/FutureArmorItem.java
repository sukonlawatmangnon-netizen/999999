package com.greatone.mod.item;

import com.greatone.mod.util.ArmorSets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * เกราะจากอนาคต - บินได้ตามใจ (จัดการใน ModEvents) + คลิกขวาปล่อยลำแสงพลังงาน (เมื่อใส่ครบชุด)
 */
public class FutureArmorItem extends ArmorItem {
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.2f, 0.9f, 1.0f), 1.8f);

    public FutureArmorItem(Type type, Properties props) {
        super(ModArmorMaterial.FUTURE, type, props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!ArmorSets.hasFuture(player)) return super.use(level, player, hand);
        if (!level.isClientSide && level instanceof ServerLevel sl && !player.getCooldowns().isOnCooldown(this)) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            double range = 48;
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.5),
                    e -> e != player && e.isAlive() && !(e instanceof TamableAnimal t && t.isOwnedBy(player)));
            for (LivingEntity e : targets) {
                Vec3 rel = e.getBoundingBox().getCenter().subtract(eye);
                double along = rel.dot(look);
                if (along < 0 || along > range) continue;
                double perp = rel.subtract(look.scale(along)).length();
                if (perp < 2.5) {
                    e.invulnerableTime = 0;
                    e.hurt(level.damageSources().indirectMagic(player, player), 80f);
                }
            }
            for (double d = 1; d < range; d += 0.6) {
                Vec3 p = eye.add(look.scale(d));
                sl.sendParticles(CYAN, p.x, p.y - 0.2, p.z, 2, 0.05, 0.05, 0.05, 0);
                if (((int) d) % 3 == 0) sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y - 0.2, p.z, 1, 0, 0, 0, 0.02);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 1.8f);
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0f, 1.4f);
            player.getCooldowns().addCooldown(this, 40);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("เกราะจากอนาคต").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        tips.add(Component.literal("ใส่ครบชุด: บินได้ตามใจ + บัฟโกงทุกอย่าง").withStyle(ChatFormatting.GRAY));
        tips.add(Component.literal("คลิกขวา (ครบชุด): ลำแสงพลังงาน 80 ดาเมจ").withStyle(ChatFormatting.GRAY));
    }
}
