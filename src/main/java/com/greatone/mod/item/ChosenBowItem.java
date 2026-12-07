package com.greatone.mod.item;

import com.greatone.mod.util.Buffs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** ธนูผู้ถูกเลือก - ไม่ต้องใช้ลูกธนู ยิง 3 ดอกพร้อมกัน ทะลุเป้า ดาเมจ 70 ต่อดอก */
public class ChosenBowItem extends BowItem {
    public ChosenBowItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
        if (!(living instanceof Player player)) return;
        int used = getUseDuration(stack) - timeLeft;
        float power = BowItem.getPowerForTime(used);
        if (power < 0.1F) return;
        if (!level.isClientSide) {
            for (int i = -1; i <= 1; i++) {
                Arrow a = new Arrow(level, player);
                a.setBaseDamage(70.0D);
                a.setCritArrow(true);
                a.setPierceLevel((byte) 6);
                a.setNoGravity(true);
                a.setGlowingTag(true);
                a.setSecondsOnFire(60);
                a.pickup = AbstractArrow.Pickup.DISALLOWED;
                a.shootFromRotation(player, player.getXRot(), player.getYRot() + i * 4.0F, 0.0F, power * 6.0F, 0.2F);
                level.addFreshEntity(a);
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.7F);
        player.awardStat(Stats.ITEM_USED.get(this));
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
        tips.add(Component.literal("ธนูของผู้ที่ถูกเลือก").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
        tips.add(Component.literal("» ไม่ต้องใช้ลูกธนู / ยิง 3 ดอก / ทะลุเป้า").withStyle(ChatFormatting.GRAY));
    }
}
