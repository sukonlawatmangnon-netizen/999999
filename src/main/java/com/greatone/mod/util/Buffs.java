package com.greatone.mod.util;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public class Buffs {
    public static void give(Player p, MobEffect e, int amp) {
        give(p, e, amp, 260);
    }

    public static void give(Player p, MobEffect e, int amp, int dur) {
        p.addEffect(new MobEffectInstance(e, dur, amp, true, false, false));
    }

    /** Buffs while holding a legendary weapon. */
    public static void weaponAura(Player p, boolean strong) {
        give(p, MobEffects.DAMAGE_BOOST, strong ? 4 : 2);
        give(p, MobEffects.MOVEMENT_SPEED, strong ? 3 : 2);
        give(p, MobEffects.DIG_SPEED, 2);
        give(p, MobEffects.DAMAGE_RESISTANCE, strong ? 3 : 2);
        give(p, MobEffects.REGENERATION, 1);
        give(p, MobEffects.FIRE_RESISTANCE, 0);
        give(p, MobEffects.NIGHT_VISION, 0, 440);
        give(p, MobEffects.DOLPHINS_GRACE, 0);
        give(p, MobEffects.WATER_BREATHING, 0);
        give(p, MobEffects.JUMP, 1);
        give(p, MobEffects.HEALTH_BOOST, strong ? 9 : 4);
        give(p, MobEffects.ABSORPTION, 4);
    }
}
