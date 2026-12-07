package com.greatone.mod.item;

import com.greatone.mod.util.Buffs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * ดาบผู้ถูกเลือก - ดาเมจพื้นฐาน 200 + ฟ้าผ่าตัดสิน 300 (รวม 500+ ต่อครั้ง = ฆ่า Warden ได้ทีเดียว)
 */
public class ChosenSwordItem extends SwordItem {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0f, 0.8f, 0.2f), 2.2f);

    public ChosenSwordItem(Properties props) {
        super(new LegendTier(8000, 0), 199, -1.8F, props); // base damage 200
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (attacker.level() instanceof ServerLevel sl) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
            if (bolt != null) {
                bolt.moveTo(target.position());
                bolt.setVisualOnly(true);
                sl.addFreshEntity(bolt);
            }
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().indirectMagic(attacker, attacker), 300f);
            sl.sendParticles(GOLD, target.getX(), target.getY() + 1, target.getZ(), 80, 0.7, 1.0, 0.7, 0.05);
            sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1, target.getZ(), 60, 0.4, 1.4, 0.4, 0.25);
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1, target.getZ(), 3, 0.5, 0.5, 0.5, 0);
            sl.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.2f, 1.2f);
        }
        return r;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!level.isClientSide && selected && entity instanceof Player p && p.tickCount % 20 == 0) {
            Buffs.weaponAura(p, true);
        }
    }

    @Override public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("ดาบของผู้ที่ถูกเลือกโดยป่าโบราณ").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        tips.add(Component.literal("» ฟ้าผ่าตัดสินทุกครั้งที่ฟัน (+300 ดาเมจเวท)").withStyle(ChatFormatting.YELLOW));
        tips.add(Component.literal("» ถือ: บัฟสุดโหด").withStyle(ChatFormatting.GRAY));
    }
}
