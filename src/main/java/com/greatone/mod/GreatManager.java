package com.greatone.mod;

import com.greatone.mod.data.GreatData;
import com.greatone.mod.entity.ForgottenGuardianEntity;
import com.greatone.mod.entity.GreatSheepEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** ตรรกะกลางของมอด: แกะตัวเดียว / นับการทรยศ / เกิดใหม่ / รางวัล */
public final class GreatManager {
    public static final int BETRAY_LIMIT = 10;
    private static int respawnTimer = -1;

    private GreatManager() {}

    public static void tick(MinecraftServer s) {
        if (respawnTimer > 0 && --respawnTimer == 0) {
            respawnTimer = -1;
            GreatData d = GreatData.get(s);
            if (d.owner != null) {
                ServerPlayer p = s.getPlayerList().getPlayer(d.owner);
                if (p != null) ensureSheep(p, true);
            }
        }
    }

    /** ทำให้แน่ใจว่าเจ้าของมีแกะตามอยู่ (ตัวเดียวทั้งโลก) */
    public static void ensureSheep(ServerPlayer p, boolean force) {
        MinecraftServer s = p.server;
        GreatData d = GreatData.get(s);
        if (!d.given) {
            d.owner = p.getUUID();
            d.given = true;
            d.setDirty();
            p.sendSystemMessage(Component.literal("§6✦ §eแกะขนเทาตัวหนึ่งเดินเข้ามาหาเจ้า... มันจะอยู่เคียงข้างเจ้าไปจนจบเกม §6✦"));
            p.sendSystemMessage(Component.literal("§7(ลูบหัวมันด้วยมือเปล่า ให้ข้าวสาลีมัน และ...อย่าทำร้ายมัน)"));
        }
        if (!p.getUUID().equals(d.owner)) return;
        if (d.kills >= BETRAY_LIMIT || d.bossActive) return;

        ServerLevel level = p.serverLevel();
        if (d.sheep != null) {
            for (ServerLevel l : s.getAllLevels()) {
                Entity e = l.getEntity(d.sheep);
                if (e instanceof GreatSheepEntity g && g.isAlive()) {
                    if (l == level && !force) return;
                    g.discard();
                }
            }
        }
        GreatSheepEntity sheep = ModEntities.GREAT_SHEEP.get().create(level);
        if (sheep == null) return;
        sheep.moveTo(p.getX() + 1.5, p.getY(), p.getZ(), p.getYRot(), 0);
        sheep.tame(p);
        level.addFreshEntity(sheep);
        d.sheep = sheep.getUUID();
        d.setDirty();
    }

    public static void scheduleRespawn(int ticks) {
        respawnTimer = ticks;
    }

    public static void warnOnHit(ServerPlayer attacker) {
        GreatData d = GreatData.get(attacker.server);
        int next = d.kills + 1;
        attacker.displayClientMessage(Component.literal("§c⚠ อย่าทำร้ายข้า... ความเชื่อใจของข้ากำลังแตกร้าว §7(ถูกฆ่าแล้ว " + d.kills + "/10)"), true);
        if (attacker.getRandom().nextInt(3) == 0) {
            attacker.sendSystemMessage(Component.literal("§e⚠ [คำเตือน] §7เจ้ากำลังพยายามฆ่าเพื่อนของเจ้า... ครั้งต่อไปคือครั้งที่ " + next + " จาก 10"));
        }
    }

    public static void onSheepDeath(GreatSheepEntity sheep, DamageSource src) {
        MinecraftServer s = sheep.getServer();
        if (s == null || !(sheep.level() instanceof ServerLevel level)) return;
        GreatData d = GreatData.get(s);
        if (!sheep.getUUID().equals(d.sheep)) return;

        if (src.getEntity() instanceof ServerPlayer killer) {
            d.kills++;
            d.setDirty();
            int k = d.kills;
            if (k < 5) {
                killer.sendSystemMessage(Component.literal("§e⚠ [คำเตือน " + k + "/10] §7แกะ: \"เจ็บนะ... ทำไมถึงทำกับข้าแบบนี้?\""));
            } else if (k == 5) {
                killer.sendSystemMessage(Component.literal("§6⚠ [คำเตือน 5/10] §fแกะ: \"ข้า...เริ่มไม่เชื่อใจเจ้าแล้ว\""));
                strike(level, sheep.position());
            } else if (k < BETRAY_LIMIT) {
                killer.sendSystemMessage(Component.literal("§c⚠ [คำเตือน " + k + "/10] §4แกะ: \"เหลืออีก " + (BETRAY_LIMIT - k) + " ครั้ง... แล้วข้าจะไม่ทนอีกต่อไป\""));
                strike(level, sheep.position());
            } else {
                d.bossActive = true;
                d.setDirty();
                ForgottenGuardianEntity.spawn(level, sheep.position(), 1, true);
                return; // ไม่เกิดใหม่แล้ว
            }
        }
        scheduleRespawn(60);
    }

    private static void strike(ServerLevel level, Vec3 pos) {
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(level);
        if (b != null) {
            b.moveTo(pos);
            b.setVisualOnly(true);
            level.addFreshEntity(b);
        }
    }

    public static void onBossDefeated(MinecraftServer s) {
        GreatData d = GreatData.get(s);
        d.bossActive = false;
        d.bossDefeated = true;
        d.setDirty();
    }

    /** จบเกม (ฆ่า Ender Dragon): แจกชุดเกราะตามเส้นทางที่เลือก */
    public static void onDragonDeath(MinecraftServer s) {
        GreatData d = GreatData.get(s);
        if (d.dragonRewarded || d.owner == null) return;
        ServerPlayer p = s.getPlayerList().getPlayer(d.owner);
        if (p == null) return;
        if (d.kills == 0) {
            p.sendSystemMessage(Component.literal("§b§l✦ แกะ: \"เจ้าไม่เคยทรยศข้าแม้สักครั้ง... รับของขวัญจากอนาคตไปเถิด\" ✦"));
            give(p, ModItems.FUTURE_HELMET.get());
            give(p, ModItems.FUTURE_CHESTPLATE.get());
            give(p, ModItems.FUTURE_LEGGINGS.get());
            give(p, ModItems.FUTURE_BOOTS.get());
            d.dragonRewarded = true;
        } else if (d.bossDefeated) {
            p.sendSystemMessage(Component.literal("§4§l✦ เสียงจากป่าโบราณ: \"เจ้าได้พิสูจน์ตนเองแล้ว... วีรบุรุษ\" ✦"));
            give(p, ModItems.HERO_HELMET.get());
            give(p, ModItems.HERO_CHESTPLATE.get());
            give(p, ModItems.HERO_LEGGINGS.get());
            give(p, ModItems.HERO_BOOTS.get());
            d.dragonRewarded = true;
        }
        d.setDirty();
    }

    private static void give(ServerPlayer p, Item item) {
        ItemStack st = new ItemStack(item);
        if (!p.addItem(st)) p.drop(st, false);
    }
}
