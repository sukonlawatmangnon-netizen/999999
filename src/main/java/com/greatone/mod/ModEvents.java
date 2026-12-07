package com.greatone.mod;

import com.greatone.mod.data.GreatData;
import com.greatone.mod.entity.ForgottenGuardianEntity;
import com.greatone.mod.entity.GreatSheepEntity;
import com.greatone.mod.util.ArmorSets;
import com.greatone.mod.util.Buffs;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ModEvents {

    // ---------- แกะ: มาอยู่กับเจ้าของตั้งแต่เริ่มเกม ----------
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) GreatManager.ensureSheep(p, false);
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) GreatManager.ensureSheep(p, true);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) GreatManager.ensureSheep(p, false);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) GreatManager.tick(e.getServer());
    }

    // ---------- คำเตือนทุกครั้งที่พยายามทำร้ายแกะ ----------
    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof GreatSheepEntity && e.getSource().getEntity() instanceof ServerPlayer p) {
            GreatManager.warnOnHit(p);
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof GreatSheepEntity sheep && !sheep.level().isClientSide) {
            GreatManager.onSheepDeath(sheep, e.getSource());
        }
        if (e.getEntity() instanceof EnderDragon dragon && dragon.getServer() != null) {
            GreatManager.onDragonDeath(dragon.getServer());
        }
    }

    // ---------- บัฟเต็มชุดเกราะ + บิน ----------
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        Player p = e.player;
        boolean future = ArmorSets.hasFuture(p);
        boolean hero = ArmorSets.hasHero(p);

        if (p.tickCount % 20 == 0) {
            if (future) {
                Buffs.give(p, MobEffects.DAMAGE_BOOST, 5);
                Buffs.give(p, MobEffects.MOVEMENT_SPEED, 3);
                Buffs.give(p, MobEffects.DAMAGE_RESISTANCE, 4);
                Buffs.give(p, MobEffects.REGENERATION, 3);
                Buffs.give(p, MobEffects.HEALTH_BOOST, 14);
                Buffs.give(p, MobEffects.ABSORPTION, 9);
                Buffs.give(p, MobEffects.SATURATION, 0);
                Buffs.give(p, MobEffects.DIG_SPEED, 3);
                Buffs.give(p, MobEffects.JUMP, 3);
                Buffs.give(p, MobEffects.FIRE_RESISTANCE, 0);
                Buffs.give(p, MobEffects.WATER_BREATHING, 0);
                Buffs.give(p, MobEffects.DOLPHINS_GRACE, 0);
                Buffs.give(p, MobEffects.NIGHT_VISION, 0, 440);
            } else if (hero) {
                Buffs.give(p, MobEffects.DAMAGE_BOOST, 3);
                Buffs.give(p, MobEffects.MOVEMENT_SPEED, 2);
                Buffs.give(p, MobEffects.DAMAGE_RESISTANCE, 2);
                Buffs.give(p, MobEffects.REGENERATION, 2);
                Buffs.give(p, MobEffects.HEALTH_BOOST, 9);
                Buffs.give(p, MobEffects.ABSORPTION, 4);
                Buffs.give(p, MobEffects.FIRE_RESISTANCE, 0);
                Buffs.give(p, MobEffects.NIGHT_VISION, 0, 440);
                Buffs.give(p, MobEffects.DIG_SPEED, 2);
            }
        }

        // บิน: เกราะจากอนาคต
        boolean flyTag = p.getPersistentData().getBoolean("greatone_fly");
        if (future) {
            if (!p.getAbilities().mayfly) {
                p.getAbilities().mayfly = true;
                p.getAbilities().setFlyingSpeed(0.15F);
                p.onUpdateAbilities();
            }
            p.getPersistentData().putBoolean("greatone_fly", true);
        } else if (flyTag) {
            p.getPersistentData().putBoolean("greatone_fly", false);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
            }
            p.getAbilities().setFlyingSpeed(0.05F);
            p.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public void onFall(LivingFallEvent e) {
        if (ArmorSets.hasFuture(e.getEntity()) || ArmorSets.hasHero(e.getEntity())) e.setCanceled(true);
    }

    // ---------- คำสั่งทดสอบ (OP) ----------
    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("greatone").requires(s -> s.hasPermission(2))
                .then(Commands.literal("reset").executes(ctx -> {
                    GreatData d = GreatData.get(ctx.getSource().getServer());
                    d.owner = null; d.sheep = null; d.kills = 0; d.given = false;
                    d.bossActive = false; d.bossDefeated = false; d.dragonRewarded = false;
                    d.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.literal("Great One data reset. Rejoin to get your sheep."), true);
                    return 1;
                }))
                .then(Commands.literal("kills").then(Commands.argument("n", IntegerArgumentType.integer(0, 9)).executes(ctx -> {
                    GreatData d = GreatData.get(ctx.getSource().getServer());
                    d.kills = IntegerArgumentType.getInteger(ctx, "n");
                    d.setDirty();
                    return 1;
                })))
                .then(Commands.literal("summon")
                        .executes(ctx -> summon(ctx.getSource().getPlayerOrException(), 1))
                        .then(Commands.argument("phase", IntegerArgumentType.integer(1, 3))
                                .executes(ctx -> summon(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "phase"))))));
    }

    private int summon(ServerPlayer p, int phase) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 pos = p.position().add(look.x * 14, 0, look.z * 14);
        ForgottenGuardianEntity.spawn(level, pos, phase, phase == 1);
        return 1;
    }
}
