package com.greatone.mod.item;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.greatone.mod.entity.GreatSheepEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

/**
 * JUDGMENT - ดาบแห่งแรงโน้มถ่วง
 * - ตีโดนศัตรู: อัดลงพื้นด้วยแรงโน้มถ่วง + ดาเมจเวทเพิ่ม
 * - คลิกขวา: Gravity Singularity ดึงทุกสิ่งในรัศมี 16 บล็อกเข้าหาตัว แล้วบดอัด
 * - ถือในมือ: บัฟครบ (เลือด/เกราะ/ความเร็ว/มองเห็นกลางคืน/กันไฟ/ดำน้ำ/โจมตี)
 */
public class JudgmentSwordItem extends SwordItem {
    private static final UUID ARMOR_ID = UUID.fromString("7a1f5e10-0c11-4a77-9a10-1d5e6a0b0001");
    private static final UUID HEALTH_ID = UUID.fromString("7a1f5e10-0c11-4a77-9a10-1d5e6a0b0002");
    private static final UUID TOUGH_ID = UUID.fromString("7a1f5e10-0c11-4a77-9a10-1d5e6a0b0003");
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.55f, 0.1f, 1.0f), 2.0f);

    public JudgmentSwordItem(Properties props) {
        super(new LegendTier(4000, 0), 79, -2.2F, props); // base damage 80
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> map = ArrayListMultimap.create(super.getAttributeModifiers(slot, stack));
        if (slot == EquipmentSlot.MAINHAND) {
            map.put(Attributes.ARMOR, new AttributeModifier(ARMOR_ID, "Judgment armor", 20, AttributeModifier.Operation.ADDITION));
            map.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(TOUGH_ID, "Judgment toughness", 12, AttributeModifier.Operation.ADDITION));
            map.put(Attributes.MAX_HEALTH, new AttributeModifier(HEALTH_ID, "Judgment health", 40, AttributeModifier.Operation.ADDITION));
        }
        return map;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (attacker.level() instanceof ServerLevel sl) {
            target.setDeltaMovement(target.getDeltaMovement().add(0, -1.6, 0));
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
            target.invulnerableTime = 0;
            target.hurt(sl.damageSources().indirectMagic(attacker, attacker), 40f);
            sl.sendParticles(VIOLET, target.getX(), target.getY() + 1, target.getZ(), 40, 0.6, 0.8, 0.6, 0.02);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY() + 1, target.getZ(), 30, 0.4, 0.8, 0.4, 0.2);
        }
        return r;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel sl && !player.getCooldowns().isOnCooldown(this)) {
            Vec3 c = player.position();
            List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16),
                    e -> e != player && e.isAlive() && !(e instanceof GreatSheepEntity)
                            && !(e instanceof TamableAnimal t && t.isOwnedBy(player)));
            for (LivingEntity e : list) {
                Vec3 pull = c.subtract(e.position());
                pull = new Vec3(pull.x, 0, pull.z).normalize().scale(1.5);
                e.setDeltaMovement(pull.x, -0.5, pull.z);
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
                e.invulnerableTime = 0;
                e.hurt(level.damageSources().indirectMagic(player, player), 35f);
            }
            for (int ring = 1; ring <= 4; ring++) {
                double rad = ring * 4;
                for (int i = 0; i < 40; i++) {
                    double a = Math.PI * 2 * i / 40;
                    sl.sendParticles(VIOLET, c.x + Math.cos(a) * rad, c.y + 0.2, c.z + Math.sin(a) * rad, 1, 0, 0.1, 0, 0);
                }
            }
            sl.sendParticles(ParticleTypes.PORTAL, c.x, c.y + 1, c.z, 200, 3, 1.5, 3, 0.5);
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5f, 0.5f);
            player.getCooldowns().addCooldown(this, 140);
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!level.isClientSide && selected && entity instanceof Player p && p.tickCount % 20 == 0) {
            com.greatone.mod.util.Buffs.weaponAura(p, false);
        }
    }

    @Override public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("ดาบระดับตำนานแห่งแรงโน้มถ่วง").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        tips.add(Component.literal("» ตี: อัดศัตรูลงพื้นด้วยแรงโน้มถ่วง").withStyle(ChatFormatting.GRAY));
        tips.add(Component.literal("» คลิกขวา: Gravity Singularity (7 วินาที)").withStyle(ChatFormatting.GRAY));
        tips.add(Component.literal("» ถือ: เลือด+เกราะ+ความเร็ว+ดำน้ำ+มองเห็นกลางคืน+กันไฟ").withStyle(ChatFormatting.GOLD));
    }
}
