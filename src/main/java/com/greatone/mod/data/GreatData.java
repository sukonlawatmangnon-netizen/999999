package com.greatone.mod.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** World-wide state: there is only ONE Great Sheep per world. */
public class GreatData extends SavedData {
    public UUID owner;
    public UUID sheep;
    public int kills;
    public boolean given;
    public boolean bossActive;
    public boolean bossDefeated;
    public boolean dragonRewarded;

    public static GreatData load(CompoundTag t) {
        GreatData d = new GreatData();
        if (t.hasUUID("Owner")) d.owner = t.getUUID("Owner");
        if (t.hasUUID("Sheep")) d.sheep = t.getUUID("Sheep");
        d.kills = t.getInt("Kills");
        d.given = t.getBoolean("Given");
        d.bossActive = t.getBoolean("BossActive");
        d.bossDefeated = t.getBoolean("BossDefeated");
        d.dragonRewarded = t.getBoolean("DragonRewarded");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        if (owner != null) t.putUUID("Owner", owner);
        if (sheep != null) t.putUUID("Sheep", sheep);
        t.putInt("Kills", kills);
        t.putBoolean("Given", given);
        t.putBoolean("BossActive", bossActive);
        t.putBoolean("BossDefeated", bossDefeated);
        t.putBoolean("DragonRewarded", dragonRewarded);
        return t;
    }

    public static GreatData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GreatData::load, GreatData::new, "greatone_data");
    }
}
