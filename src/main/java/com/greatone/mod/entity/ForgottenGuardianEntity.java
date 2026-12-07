package com.greatone.mod.entity;

import com.greatone.mod.GreatManager;
import com.greatone.mod.ModEntities;
import com.greatone.mod.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * ผู้ยิ่งใหญ่ที่ถูกลืม - ผู้พิทักษ์ป่าโบราณ
 *
 * เฟส 1: โกเล็มแกะ (600 HP)   - ช้า แต่พุ่งชนแรงมาก (หลบได้)
 * เฟส 2: ผู้พิทักษ์โบราณ (1200 HP) - แกะในตำนานตัวมหึมา ใหญ่กว่า Ender Dragon, เปลี่ยนพื้นเป็นป่า, เรียกลูกน้อง
 * เฟส 3: ร่างแท้จริง (6000 HP, ถึกสุดๆ) - มือ 12 มือ 12 พลัง, ท่าไม้ตายคลื่นพลังทั่วสนาม
 *
 * HP เก็บเป็นค่าเสมือน (virtual) เพราะ attribute max_health ของ Minecraft จำกัดที่ 1024
 */
public class ForgottenGuardianEntity extends Monster {
    // ---------------------------------------------------------------- tuning
    public static final float[] PHASE_HP = {600f, 1200f, 6000f};
    private static final float[] REGEN_PER_SEC = {2f, 6f, 14f};
    private static final float[] DIM_W = {1.6f, 7.0f, 3.5f};
    private static final float[] DIM_H = {3.0f, 10.0f, 10.0f};
    private static final float[] SPEED = {0.19f, 0.30f, 0.5f};
    private static final float[] ATTACK = {28f, 42f, 36f};
    private static final float[] ULT_AT = {0.66f, 0.33f, 0.10f};
    private static final int CUT_LEN_1 = 140, CUT_LEN_2 = 170, CUT_LEN_3 = 250;
    private static final int DEATH_LEN = 220;

    private static final DustParticleOptions CRIMSON = new DustParticleOptions(new Vector3f(0.85f, 0.05f, 0.12f), 2.4f);
    private static final DustParticleOptions ASH = new DustParticleOptions(new Vector3f(0.75f, 0.75f, 0.72f), 2.0f);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.5f, 0.1f, 0.9f), 2.2f);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1f, 0.8f, 0.25f), 2.0f);

    private static final Set<Block> CONVERTIBLE = Set.of(Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.SNOW_BLOCK,
            Blocks.COARSE_DIRT, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.PODZOL,
            Blocks.MYCELIUM, Blocks.POWDER_SNOW, Blocks.PACKED_ICE, Blocks.ICE, Blocks.MUD, Blocks.DIRT);

    // ---------------------------------------------------------------- synced data
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(ForgottenGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAST_HAND = SynchedEntityData.defineId(ForgottenGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRANSFORM = SynchedEntityData.defineId(ForgottenGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(ForgottenGuardianEntity.class, EntityDataSerializers.BOOLEAN);

    private enum State { IDLE, CHARGE_WINDUP, CHARGE_DASH, STOMP_WINDUP, ULT_CHARGE, ULT_WAVE }

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.literal("Boss"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

    private float maxHp = PHASE_HP[0];
    private float hp = PHASE_HP[0];
    private int cutsceneTo = 0;
    private int cutTick = 0;
    private int attackCooldown = 60;
    private int sinceHurt = 0;
    private int lastHitTick = -10;
    private int castTimer = 0;
    private int pendingHand = 0;
    private int lastHand = -1;
    private int ultDone = 0;
    private double ultRadius = 0;
    private int stateTick = 0;
    private State state = State.IDLE;
    private Vec3 dashDir = Vec3.ZERO;
    private final Set<UUID> hitSet = new HashSet<>();
    private int lastBarPct = -1;

    public ForgottenGuardianEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.MOVEMENT_SPEED, SPEED[0])
                .add(Attributes.ATTACK_DAMAGE, ATTACK[0])
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 0.0);
    }

    /** เรียกจากระบบแกะ (intro=true => คัตซีนกลายร่างจากแกะ) */
    public static ForgottenGuardianEntity spawn(ServerLevel level, Vec3 pos, int phase, boolean intro) {
        ForgottenGuardianEntity b = ModEntities.FORGOTTEN_GUARDIAN.get().create(level);
        if (b == null) return null;
        b.moveTo(pos.x, pos.y + (phase == 3 ? 4 : phase == 2 ? 1 : 0), pos.z, 0, 0);
        b.setPhase(phase);
        if (intro) {
            b.cutsceneTo = 1;
            b.cutTick = 0;
        }
        level.addFreshEntity(b);
        return b;
    }

    // ---------------------------------------------------------------- basics
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, 1);
        this.entityData.define(CAST_HAND, -1);
        this.entityData.define(TRANSFORM, 0);
        this.entityData.define(CHARGING, false);
    }

    public int getPhase() { return Mth.clamp(this.entityData.get(PHASE), 1, 3); }
    public int getCastHand() { return this.entityData.get(CAST_HAND); }
    public int getTransform() { return this.entityData.get(TRANSFORM); }
    public boolean isCharging() { return this.entityData.get(CHARGING); }

    private void setPhase(int p) {
        this.entityData.set(PHASE, p);
        this.maxHp = PHASE_HP[p - 1];
        this.hp = this.maxHp;
        applyStats();
        this.setNoGravity(p == 3);
        this.refreshDimensions();
        syncHealth();
    }

    private void applyStats() {
        int i = getPhase() - 1;
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED[i]);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(ATTACK[i]);
    }

    private void syncHealth() {
        this.setHealth((float) Math.max(1.0, hp / maxHp * getMaxHealth()));
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        int i = Mth.clamp(this.entityData.get(PHASE), 1, 3) - 1;
        return EntityDimensions.fixed(DIM_W[i], DIM_H[i]);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (PHASE.equals(key)) this.refreshDimensions();
        super.onSyncedDataUpdated(key);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 40f));
        // ไม่ล็อคผู้เล่นคนเดียว: ใครตีมันก็ถูกเล็ง (HurtByTarget) + ผู้เล่นที่ใกล้ที่สุด
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 0, false, false,
                e -> e instanceof Player p && !p.isCreative() && !p.isSpectator()));
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public void knockback(double s, double x, double z) { }
    @Override protected SoundEvent getAmbientSound() { return getPhase() == 3 ? SoundEvents.WARDEN_AMBIENT : SoundEvents.RAVAGER_ROAR; }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return SoundEvents.IRON_GOLEM_DAMAGE; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_DEATH; }
    @Override protected void playStepSound(BlockPos pos, BlockState st) { this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.5f, 0.6f); }
    @Override protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recent) { }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bossEvent.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bossEvent.removePlayer(p);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bossEvent.removeAllPlayers();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("GPhase", getPhase());
        t.putFloat("GHp", hp);
        t.putInt("GUlt", ultDone);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("GPhase")) {
            int p = Mth.clamp(t.getInt("GPhase"), 1, 3);
            this.entityData.set(PHASE, p);
            this.maxHp = PHASE_HP[p - 1];
            this.hp = t.contains("GHp") ? t.getFloat("GHp") : maxHp;
            this.ultDone = t.getInt("GUlt");
            applyStats();
            setNoGravity(p == 3);
            syncHealth();
        }
    }

    // ---------------------------------------------------------------- damage
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide || isDeadOrDying()) return false;
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount); // /kill, void
        if (cutsceneTo != 0) return false;
        if (src.getEntity() == this || (src.getEntity() instanceof LivingEntity le && (le instanceof ForgottenGuardianEntity || isMinion(le)))) return false;
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypeTags.IS_DROWNING)
                || src.is(DamageTypes.IN_WALL) || src.is(DamageTypes.FLY_INTO_WALL)) return false;
        if (tickCount - lastHitTick < 4) return false;
        lastHitTick = tickCount;

        float dmg = amount;
        switch (getPhase()) {
            case 2 -> dmg = amount * 0.8f;
            case 3 -> dmg = amount < 15f ? amount * 0.1f : Math.min(amount * 0.5f, 400f); // อาวุธอ่อนแทบไม่เข้า
            default -> { }
        }
        if (state == State.ULT_CHARGE) dmg *= 0.5f;

        hp -= dmg;
        sinceHurt = 0;
        if (src.getEntity() instanceof LivingEntity attacker) setLastHurtByMob(attacker);
        syncHealth();
        level().broadcastEntityEvent(this, (byte) 2);

        if (hp <= 0) {
            if (getPhase() < 3) {
                hp = 1;
                beginCutscene(getPhase() + 1);
            } else {
                hp = 0;
                setHealth(0f);
                die(src);
            }
        }
        return true;
    }

    @Override
    public void die(DamageSource src) {
        super.die(src);
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(CHARGING, false);
        entityData.set(CAST_HAND, -1);
    }

    // ---------------------------------------------------------------- helpers
    private static boolean isMinion(Entity e) { return e.getPersistentData().getBoolean("greatone_minion"); }

    public boolean isEnemy(LivingEntity e) {
        if (e == this || e instanceof ForgottenGuardianEntity || e instanceof GreatSheepEntity || isMinion(e) || !e.isAlive()) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
        return e instanceof Monster || e == getLastHurtByMob();
    }

    private List<LivingEntity> enemies(double r) {
        double rr = r + getBbWidth() / 2;
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, r, r), this::isEnemy).stream()
                .filter(e -> Math.hypot(e.getX() - getX(), e.getZ() - getZ()) <= rr).toList();
    }

    private void hit(LivingEntity e, float dmg) {
        e.invulnerableTime = 0;
        e.hurt(level().damageSources().indirectMagic(this, this), dmg);
    }

    private void melee(LivingEntity e, float dmg) {
        e.invulnerableTime = 0;
        e.hurt(level().damageSources().mobAttack(this), dmg);
    }

    private void push(LivingEntity e, double strength, double up) {
        Vec3 d = e.position().subtract(position());
        d = new Vec3(d.x, 0, d.z).normalize().scale(strength);
        e.setDeltaMovement(d.x, up, d.z);
        e.hurtMarked = true;
    }

    private List<ServerPlayer> nearbyPlayers() {
        return ((ServerLevel) level()).getPlayers(p -> p.distanceToSqr(this) < 90 * 90);
    }

    private void broadcast(String msg) {
        Component c = Component.literal(msg);
        for (ServerPlayer p : nearbyPlayers()) p.sendSystemMessage(c);
    }

    private void title(String main, String sub) {
        for (ServerPlayer p : nearbyPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 60, 25));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(main)));
        }
    }

    private void sound(SoundEvent s, float vol, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    private void lightning(ServerLevel sl, Vec3 pos, boolean visual) {
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(sl);
        if (b != null) {
            b.moveTo(pos);
            b.setVisualOnly(visual);
            sl.addFreshEntity(b);
        }
    }

    private void ring(ServerLevel sl, ParticleOptions p, Vec3 c, double r, int n, double yOff) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            sl.sendParticles(p, c.x + Math.cos(a) * r, c.y + yOff, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    private void faceTarget(LivingEntity t) {
        double dx = t.getX() - getX(), dz = t.getZ() - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private Vec3 forward() {
        float y = getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(y), 0, Mth.cos(y));
    }

    /** ตำแหน่งมือที่ i (วางเป็นวงกลม 12 มือ เหมือนในภาพ) */
    private Vec3 handPos(int i) {
        double th = i * (Math.PI * 2 / 12.0);
        double reach = 4.6;
        float y = getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(Mth.cos(y), 0, Mth.sin(y));
        return position().add(0, 6.0, 0).add(right.scale(Math.sin(th) * reach)).add(0, Math.cos(th) * reach, 0);
    }

    // ---------------------------------------------------------------- boss bar
    private void updateBar() {
        float prog = Mth.clamp(hp / maxHp, 0f, 1f);
        int pct = (int) Math.ceil(prog * 100);
        bossEvent.setProgress(prog);
        int ph = getPhase();
        if (pct != lastBarPct || tickCount % 40 == 0) {
            lastBarPct = pct;
            String name = switch (ph) {
                case 1 -> "§4§l☠ §c§lผู้ยิ่งใหญ่ที่ถูกลืม §4§l☠ §7[เฟส 1/3]";
                case 2 -> "§5§l⚔ §d§lผู้พิทักษ์โบราณ §5§l⚔ §7[เฟส 2/3]";
                default -> "§f§l❖ §b§lผู้พิทักษ์โบราณ §f· §7มือทั้งสิบสอง §f§l❖ §7[เฟส 3/3]";
            };
            bossEvent.setName(Component.literal(name + " §f" + pct + "%"));
        }
        bossEvent.setColor(state == State.ULT_CHARGE || state == State.ULT_WAVE ? BossEvent.BossBarColor.YELLOW
                : ph == 1 ? BossEvent.BossBarColor.RED : ph == 2 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.WHITE);
        bossEvent.setOverlay(ph == 3 ? BossEvent.BossBarOverlay.NOTCHED_12 : ph == 2 ? BossEvent.BossBarOverlay.NOTCHED_20 : BossEvent.BossBarOverlay.NOTCHED_10);
        bossEvent.setDarkenScreen(ph == 3);
        bossEvent.setCreateWorldFog(ph == 3);
    }

    // ---------------------------------------------------------------- main AI
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl) || isDeadOrDying()) return;
        sinceHurt++;

        if (cutsceneTo != 0) {
            tickCutscene(sl);
            updateBar();
            return;
        }
        if (tickCount % 20 == 0 && sinceHurt > 60 && hp < maxHp) {
            hp = Math.min(maxHp, hp + REGEN_PER_SEC[getPhase() - 1]);
            syncHealth();
        }
        if (tickCount % 5 == 0) updateBar();

        int ph = getPhase();
        if (ph >= 2) {
            if (tickCount % 3 == 0) greenify(sl);
            if (tickCount % 40 == 0) aggroMobs(sl);
            if (tickCount % 4 == 0) breakBlocks(sl);
            if (tickCount % 6 == 0) {
                sl.sendParticles(ph == 3 ? ParticleTypes.CLOUD : ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + getBbHeight() * 0.5, getZ(),
                        6, getBbWidth() * 0.5, getBbHeight() * 0.4, getBbWidth() * 0.5, 0.02);
            }
        }

        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) {
            state = State.IDLE;
            entityData.set(CHARGING, false);
            if (ph == 3) setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        ai(sl, t);
    }

    private void ai(ServerLevel sl, LivingEntity t) {
        double dist = distanceTo(t);
        int ph = getPhase();
        if (state != State.CHARGE_DASH) faceTarget(t);
        if (attackCooldown > 0) attackCooldown--;

        if (castTimer > 0) {
            castTimer--;
            if (castTimer == 5) {
                castHand(sl, pendingHand, t);
                if (hp < maxHp * 0.5f) castHand(sl, (pendingHand + 6) % 12, t);
            }
            if (castTimer == 0) entityData.set(CAST_HAND, -1);
        }

        switch (state) {
            case IDLE -> {
                move(t, dist);
                if (ph == 3 && ultDone < 3 && hp <= maxHp * ULT_AT[ultDone]) {
                    startUlt(sl);
                } else if (attackCooldown <= 0) {
                    chooseAttack(sl, t, dist);
                }
            }
            case CHARGE_WINDUP -> {
                stateTick++;
                setDeltaMovement(0, getDeltaMovement().y, 0);
                Vec3 f = forward();
                sl.sendParticles(CRIMSON, getX() + f.x * 2, getY() + 1, getZ() + f.z * 2, 8, 0.8, 0.8, 0.8, 0.01);
                if (stateTick % 8 == 0) sound(SoundEvents.RAVAGER_ROAR, 1.5f, 0.6f);
                if (stateTick >= (ph == 1 ? 28 : 20)) {
                    state = State.CHARGE_DASH;
                    stateTick = 0;
                    Vec3 d = t.position().subtract(position());
                    dashDir = new Vec3(d.x, 0, d.z).normalize();
                    hitSet.clear();
                    sound(SoundEvents.ENDER_DRAGON_GROWL, 1.5f, 0.8f);
                }
            }
            case CHARGE_DASH -> {
                stateTick++;
                setDeltaMovement(dashDir.x * 1.35, getDeltaMovement().y, dashDir.z * 1.35);
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.0, 0.3, 1.0), this::isEnemy)) {
                    if (hitSet.add(e.getUUID())) {
                        melee(e, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                        push(e, 2.4, 0.7);
                    }
                }
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 6, getBbWidth() * 0.4, 0.2, getBbWidth() * 0.4, 0.02);
                if (stateTick % 3 == 0) breakBlocks(sl);
                if (stateTick >= 16 || (horizontalCollision && stateTick > 4)) {
                    state = State.IDLE;
                    entityData.set(CHARGING, false);
                    attackCooldown = ph == 1 ? 90 : 55;
                    if (horizontalCollision) sound(SoundEvents.GENERIC_EXPLODE, 1.2f, 0.7f);
                }
            }
            case STOMP_WINDUP -> {
                stateTick++;
                setDeltaMovement(0, getDeltaMovement().y, 0);
                ring(sl, VIOLET, position(), 3 + stateTick * 0.3, 24, 0.2);
                if (stateTick >= 24) {
                    stomp(sl);
                    state = State.IDLE;
                    attackCooldown = 60;
                }
            }
            case ULT_CHARGE -> ultCharge(sl);
            case ULT_WAVE -> ultWave(sl);
        }
    }

    private void move(LivingEntity t, double dist) {
        int ph = getPhase();
        Vec3 toT = t.position().subtract(position());
        Vec3 flat = new Vec3(toT.x, 0, toT.z);
        if (ph == 3) {
            double hd = flat.length();
            Vec3 mv = Vec3.ZERO;
            if (hd > 18) mv = flat.normalize().scale(0.9);
            else if (hd < 10) mv = flat.normalize().scale(-0.5);
            double dy = (t.getY() + 5.5) - getY();
            mv = mv.add(0, Mth.clamp(dy * 0.15, -0.6, 0.6), 0);
            setDeltaMovement(getDeltaMovement().scale(0.6).add(mv.scale(0.4)));
        } else {
            double stop = ph == 1 ? 2.5 : 6.0;
            double sp = getAttributeValue(Attributes.MOVEMENT_SPEED);
            if (flat.length() > stop) {
                Vec3 v = flat.normalize().scale(sp);
                setDeltaMovement(v.x, getDeltaMovement().y, v.z);
                if (horizontalCollision && onGround()) setDeltaMovement(v.x, 0.6, v.z);
            }
        }
    }

    private void chooseAttack(ServerLevel sl, LivingEntity t, double dist) {
        int ph = getPhase();
        if (ph == 1) {
            // เฟส 1: มีแค่ท่าพุ่งชน (เห็นท่าเตรียมชัด หลบได้)
            if (dist < 30) {
                state = State.CHARGE_WINDUP;
                stateTick = 0;
                entityData.set(CHARGING, true);
            }
            return;
        }
        if (ph == 2) {
            int r = random.nextInt(100);
            if (r < 28) { state = State.CHARGE_WINDUP; stateTick = 0; entityData.set(CHARGING, true); }
            else if (r < 50) { state = State.STOMP_WINDUP; stateTick = 0; }
            else if (r < 68) startCast(6);   // เรียกลูกน้อง
            else if (r < 84) startCast(1);   // เปลวไฟ
            else startCast(0);               // แรงโน้มถ่วง
            if (state == State.IDLE) attackCooldown = 45;
            return;
        }
        int h;
        do { h = random.nextInt(12); } while (h == lastHand);
        startCast(h);
        attackCooldown = 18 + random.nextInt(10); // เร็ว
    }

    private void startCast(int hand) {
        lastHand = hand;
        pendingHand = hand;
        castTimer = 14;
        entityData.set(CAST_HAND, hand);
        if (level() instanceof ServerLevel sl) {
            Vec3 hp = getPhase() == 3 ? handPos(hand) : position().add(0, getBbHeight() * 0.6, 0);
            sl.sendParticles(CRIMSON, hp.x, hp.y, hp.z, 25, 0.5, 0.5, 0.5, 0.05);
            sl.sendParticles(ParticleTypes.END_ROD, hp.x, hp.y, hp.z, 10, 0.3, 0.3, 0.3, 0.1);
        }
        sound(SoundEvents.EVOKER_PREPARE_ATTACK, 2f, 0.6f);
        if (getPhase() == 2) attackCooldown = 45;
    }

    // ---------------------------------------------------------------- attacks
    private void stomp(ServerLevel sl) {
        sound(SoundEvents.GENERIC_EXPLODE, 2f, 0.5f);
        sound(SoundEvents.WARDEN_SONIC_BOOM, 2f, 0.6f);
        for (int r = 2; r <= 18; r += 2) {
            ring(sl, VIOLET, position(), r, r * 4, 0.3);
            ring(sl, ParticleTypes.CLOUD, position(), r, r * 2, 0.3);
        }
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.5, getZ(), 3, 3, 0.5, 3, 0);
        for (LivingEntity e : enemies(18)) {
            hit(e, 32f);
            push(e, 2.2, 1.0);
        }
    }

    /** 12 มือ 12 พลัง */
    private void castHand(ServerLevel sl, int i, LivingEntity t) {
        Vec3 hp = getPhase() == 3 ? handPos(i) : position().add(0, getBbHeight() * 0.6, 0);
        sl.sendParticles(CRIMSON, hp.x, hp.y, hp.z, 40, 0.8, 0.8, 0.8, 0.1);
        switch (i) {
            case 0 -> { // มือที่ 1: แรงโน้มถ่วง (Gravity Crush)
                sound(SoundEvents.WARDEN_SONIC_CHARGE, 2f, 0.5f);
                for (LivingEntity e : enemies(26)) {
                    Vec3 pull = position().subtract(e.position());
                    pull = new Vec3(pull.x, 0, pull.z).normalize().scale(1.3);
                    e.setDeltaMovement(pull.x, -1.2, pull.z);
                    e.hurtMarked = true;
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                    hit(e, 22f);
                }
                ring(sl, VIOLET, position(), 10, 50, 0.3);
                ring(sl, VIOLET, position(), 18, 80, 0.3);
            }
            case 1 -> { // มือที่ 2: เปลวไฟ (Flame Wave)
                sound(SoundEvents.BLAZE_SHOOT, 2f, 0.5f);
                Vec3 f = t.position().subtract(hp).normalize();
                for (int s = 1; s < 28; s++) {
                    Vec3 p = hp.add(f.scale(s));
                    sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 6, s * 0.06, s * 0.06, s * 0.06, 0.02);
                    sl.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 1, 0.3, 0.3, 0.3, 0);
                }
                for (LivingEntity e : enemies(30)) {
                    Vec3 d = e.position().add(0, 1, 0).subtract(hp).normalize();
                    if (d.dot(f) > 0.85) {
                        e.setSecondsOnFire(10);
                        hit(e, 18f);
                    }
                }
            }
            case 2 -> { // มือที่ 3: สายฟ้าฟาด
                for (LivingEntity e : enemies(40)) lightning(sl, e.position(), false);
                lightning(sl, t.position().add(random.nextInt(7) - 3, 0, random.nextInt(7) - 3), false);
            }
            case 3 -> { // มือที่ 4: น้ำแข็ง (Frost)
                sound(SoundEvents.PLAYER_HURT_FREEZE, 2f, 0.6f);
                for (LivingEntity e : enemies(20)) {
                    e.setTicksFrozen(300);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
                    hit(e, 12f);
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1, e.getZ(), 40, 0.5, 1, 0.5, 0.05);
                }
                ring(sl, ParticleTypes.SNOWFLAKE, position(), 12, 80, 1);
            }
            case 4 -> { // มือที่ 5: สลายชีวิต (Decay)
                for (LivingEntity e : enemies(24)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 160, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 2));
                    hit(e, 10f);
                    sl.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY() + 1, e.getZ(), 30, 0.5, 1, 0.5, 0.05);
                }
            }
            case 5 -> { // มือที่ 6: คลื่นกระแทก (Shockwave)
                sound(SoundEvents.GENERIC_EXPLODE, 2f, 0.6f);
                for (int r = 2; r <= 16; r += 2) ring(sl, ASH, position(), r, r * 4, 0.5);
                for (LivingEntity e : enemies(16)) {
                    hit(e, 24f);
                    push(e, 3.0, 0.9);
                }
            }
            case 6 -> { // มือที่ 7: เรียกลูกน้อง (Summon)
                sound(SoundEvents.EVOKER_CAST_SPELL, 2f, 0.5f);
                int alive = level().getEntitiesOfClass(Vex.class, getBoundingBox().inflate(60), VexMinion::test).size();
                if (alive < 8) {
                    for (int k = 0; k < 4; k++) {
                        Vex v = EntityType.VEX.create(sl);
                        if (v == null) continue;
                        v.moveTo(getX() + random.nextInt(9) - 4, getY() + 3, getZ() + random.nextInt(9) - 4, 0, 0);
                        v.getPersistentData().putBoolean("greatone_minion", true);
                        v.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                        v.setOwner(this);
                        v.setBoundOrigin(blockPosition());
                        v.setLimitedLife(20 * 40);
                        v.setTarget(t);
                        sl.addFreshEntity(v);
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, v.getX(), v.getY(), v.getZ(), 15, 0.4, 0.4, 0.4, 0.05);
                    }
                }
                Vec3 f = t.position().subtract(position());
                f = new Vec3(f.x, 0, f.z).normalize();
                for (int s = 1; s <= 8; s++) {
                    Vec3 p = position().add(f.scale(s * 2));
                    sl.addFreshEntity(new EvokerFangs(sl, p.x, t.getY(), p.z, getYRot(), s * 2, this));
                }
            }
            case 7 -> { // มือที่ 8: ความมืด (Blind)
                for (LivingEntity e : enemies(36)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    hit(e, 8f);
                }
                sl.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 4, getZ(), 120, 6, 4, 6, 0.1);
            }
            case 8 -> { // มือที่ 9: คมดาบเงา (Blade slash)
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.5f);
                Vec3 f = t.getEyePosition().subtract(hp).normalize();
                for (int s = 1; s < 40; s++) {
                    Vec3 p = hp.add(f.scale(s));
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    sl.sendParticles(ASH, p.x, p.y, p.z, 3, 0.2, 0.2, 0.2, 0);
                }
                for (LivingEntity e : enemies(42)) {
                    Vec3 rel = e.getBoundingBox().getCenter().subtract(hp);
                    double along = rel.dot(f);
                    if (along > 0 && rel.subtract(f.scale(along)).length() < 2.5) hit(e, 34f);
                }
            }
            case 9 -> { // มือที่ 10: อุกกาบาต (Meteor rain)
                for (int k = 0; k < 8; k++) {
                    double x = t.getX() + random.nextInt(25) - 12, z = t.getZ() + random.nextInt(25) - 12;
                    double y = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(x, 0, z)).getY();
                    sl.sendParticles(ParticleTypes.FALLING_LAVA, x, y + 25, z, 30, 0.5, 8, 0.5, 0);
                    sl.explode(this, x, y, z, 3.5f, Level.ExplosionInteraction.MOB);
                    sl.sendParticles(ParticleTypes.LAVA, x, y + 1, z, 20, 1, 1, 1, 0.1);
                }
            }
            case 10 -> { // มือที่ 11: ดูดชีวิต (Life drain)
                float healed = 0;
                for (LivingEntity e : enemies(24)) {
                    hit(e, 18f);
                    healed += 40f;
                    Vec3 from = e.position().add(0, 1, 0);
                    Vec3 to = position().add(0, getBbHeight() * 0.6, 0);
                    for (int s = 0; s < 20; s++) {
                        Vec3 p = from.lerp(to, s / 20.0);
                        sl.sendParticles(CRIMSON, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }
                this.hp = Math.min(this.maxHp, this.hp + healed);
                syncHealth();
            }
            default -> { // มือที่ 12: ลูกพลังว่างเปล่า (Void orb)
                sound(SoundEvents.WITHER_SHOOT, 2f, 0.6f);
                Vec3 f = t.getEyePosition().subtract(hp).normalize();
                for (int k = -1; k <= 1; k++) {
                    Vec3 d = f.yRot(k * 0.25f);
                    WitherSkull s = new WitherSkull(sl, this, d.x, d.y, d.z);
                    s.setPos(hp.x, hp.y, hp.z);
                    s.setDangerous(true);
                    sl.addFreshEntity(s);
                }
            }
        }
    }

    /** helper สำหรับนับลูกน้อง */
    private static final class VexMinion {
        static boolean test(Vex v) { return isMinion(v) && v.isAlive(); }
    }

    // ---------------------------------------------------------------- ultimate
    private void startUlt(ServerLevel sl) {
        state = State.ULT_CHARGE;
        stateTick = 0;
        ultDone++;
        entityData.set(CHARGING, true);
        title("§c§l⚠ ท่าไม้ตาย ⚠", "§7ผู้พิทักษ์กำลังรวบรวมพลังทั้งหมด... ขึ้นที่สูงหรือหาที่กำบัง!");
        broadcast("§f§l[ผู้พิทักษ์โบราณ]§c ข้าจะรวบรวมพลังทั้งหมด... แล้วลบเจ้าให้สิ้นซาก!");
    }

    private void ultCharge(ServerLevel sl) {
        stateTick++;
        setDeltaMovement(getDeltaMovement().scale(0.5));
        Vec3 c = position().add(0, 6, 0);
        double prog = stateTick / 130.0;
        for (int k = 0; k < 14; k++) {
            double a = random.nextDouble() * Math.PI * 2;
            double b = random.nextDouble() * Math.PI - Math.PI / 2;
            double R = 16 - 12 * prog;
            Vec3 p = c.add(Math.cos(a) * Math.cos(b) * R, Math.sin(b) * R, Math.sin(a) * Math.cos(b) * R);
            Vec3 v = c.subtract(p).normalize().scale(0.5);
            sl.sendParticles(random.nextBoolean() ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
        }
        ring(sl, GOLD, c, 3 + prog * 3, 36, Math.sin(stateTick * 0.2));
        if (stateTick % 10 == 0) sound(SoundEvents.BEACON_AMBIENT, 3f, 0.5f + (float) prog * 1.5f);
        if (stateTick % 30 == 0) lightning(sl, position().add(random.nextInt(30) - 15, 0, random.nextInt(30) - 15), true);
        if (stateTick == 130) {
            state = State.ULT_WAVE;
            ultRadius = 2;
            hitSet.clear();
            sound(SoundEvents.ENDER_DRAGON_GROWL, 4f, 0.5f);
            sound(SoundEvents.GENERIC_EXPLODE, 4f, 0.4f);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 6, 4, 4, 4, 0);
            sl.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 3, 1, 1, 1, 0);
            broadcast("§f§l[ผู้พิทักษ์โบราณ]§e ——— จงสลายไป!!! ———");
        }
    }

    private void ultWave(ServerLevel sl) {
        stateTick++;
        ultRadius += 2.2;
        double cx = getX(), cz = getZ();
        int n = (int) Math.min(240, ultRadius * 3.5);
        boolean grief = sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double x = cx + Math.cos(a) * ultRadius, z = cz + Math.sin(a) * ultRadius;
            BlockPos gp = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(x, 0, z));
            sl.sendParticles(GOLD, x, gp.getY() + 0.5, z, 1, 0, 1.2, 0, 0);
            if (i % 2 == 0) sl.sendParticles(ParticleTypes.END_ROD, x, gp.getY() + 1.5, z, 1, 0, 0.8, 0, 0.05);
            if (i % 5 == 0) sl.sendParticles(ParticleTypes.EXPLOSION, x, gp.getY() + 1, z, 1, 0, 0, 0, 0);
            if (grief && i % 2 == 0 && sl.hasChunkAt(gp)) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos bp = gp.offset(0, dy, 0);
                    BlockState bs = sl.getBlockState(bp);
                    float hard = bs.getDestroySpeed(sl, bp);
                    if (!bs.isAir() && hard >= 0 && hard < 8) sl.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        for (LivingEntity e : enemies(70)) {
            double hd = Math.hypot(e.getX() - cx, e.getZ() - cz);
            if (hd <= ultRadius + 1 && hd >= ultRadius - 4.5 && !hitSet.contains(e.getUUID())) {
                int ground = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, e.blockPosition()).getY();
                if (e.getY() > ground + 6) continue; // บินสูงเพื่อหลบได้
                hitSet.add(e.getUUID());
                hit(e, 48f);
                push(e, 2.5, 1.1);
            }
        }
        if (stateTick % 3 == 0) sound(SoundEvents.GENERIC_EXPLODE, 3f, 0.6f);
        if (ultRadius >= 62) {
            state = State.IDLE;
            entityData.set(CHARGING, false);
            attackCooldown = 70;
        }
    }

    // ---------------------------------------------------------------- environment
    /** เปลี่ยนทะเลทราย/หิมะ/ทุกที่ให้กลายเป็นพื้นป่า */
    private void greenify(ServerLevel sl) {
        for (int i = 0; i < 12; i++) {
            int dx = random.nextInt(65) - 32, dz = random.nextInt(65) - 32;
            if (dx * dx + dz * dz > 1024) continue;
            BlockPos col = new BlockPos(getBlockX() + dx, 0, getBlockZ() + dz);
            if (!sl.hasChunkAt(col)) continue;
            BlockPos g = sl.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, col).below();
            BlockState s = sl.getBlockState(g);
            if (s.is(Blocks.SNOW) || s.is(Blocks.DEAD_BUSH) || s.is(Blocks.CACTUS)) {
                sl.setBlock(g, Blocks.AIR.defaultBlockState(), 3);
                g = g.below();
                s = sl.getBlockState(g);
            }
            if (CONVERTIBLE.contains(s.getBlock())) {
                sl.setBlock(g, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                BlockPos up = g.above();
                if (sl.getBlockState(up).isAir()) {
                    float r = random.nextFloat();
                    if (r < 0.30f) sl.setBlock(up, Blocks.GRASS.defaultBlockState(), 3);
                    else if (r < 0.36f) sl.setBlock(up, Blocks.FERN.defaultBlockState(), 3);
                    else if (r < 0.40f) sl.setBlock(up, random.nextBoolean() ? Blocks.POPPY.defaultBlockState() : Blocks.LILY_OF_THE_VALLEY.defaultBlockState(), 3);
                }
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, g.getX() + 0.5, g.getY() + 1.2, g.getZ() + 0.5, 2, 0.3, 0.2, 0.3, 0);
            }
        }
    }

    /** สัตว์/มอนสเตอร์ทุกตัวที่โจมตีได้ จะมองผู้เล่นเป็นศัตรู และเร็วขึ้น (ดาเมจตามปกติของตัวมัน = เบา) */
    private void aggroMobs(ServerLevel sl) {
        List<Mob> mobs = sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(48),
                m -> m != this && !(m instanceof GreatSheepEntity) && !isMinion(m)
                        && m.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE));
        for (Mob m : mobs) {
            Player pl = sl.getNearestPlayer(m, 48);
            if (pl != null && !pl.isCreative() && !pl.isSpectator()) {
                if (m.getTarget() == null) m.setTarget(pl);
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, true, false));
            }
        }
    }

    private void breakBlocks(ServerLevel sl) {
        if (!sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        if (getPhase() == 1 && state != State.CHARGE_DASH) return;
        AABB box = getBoundingBox().inflate(0.3);
        BlockPos.betweenClosedStream(box).forEach(bp -> {
            BlockState bs = sl.getBlockState(bp);
            if (bs.isAir()) return;
            float hard = bs.getDestroySpeed(sl, bp);
            if (hard >= 0 && hard <= 50) sl.setBlock(bp.immutable(), Blocks.AIR.defaultBlockState(), 3);
        });
    }

    // ---------------------------------------------------------------- cutscenes (transformations)
    private void beginCutscene(int to) {
        cutsceneTo = to;
        cutTick = 0;
        state = State.IDLE;
        castTimer = 0;
        entityData.set(CAST_HAND, -1);
        entityData.set(CHARGING, false);
    }

    private void tickCutscene(ServerLevel sl) {
        cutTick++;
        int to = cutsceneTo;
        int len = to == 1 ? CUT_LEN_1 : to == 2 ? CUT_LEN_2 : CUT_LEN_3;
        entityData.set(TRANSFORM, cutTick);
        setDeltaMovement(0, to == 3 ? 0.03 : getDeltaMovement().y, 0);
        getNavigation().stop();
        LivingEntity nearest = sl.getNearestPlayer(this, 80);
        if (nearest != null) faceTarget(nearest);

        // spiral aura
        Vec3 c = position();
        for (int k = 0; k < 3; k++) {
            double a = cutTick * 0.3 + k * 2.09;
            double r = 1.5 + Math.min(cutTick * 0.03, 3.5) * (to == 2 ? 2.2 : 1.0);
            double y = (cutTick * 0.2 + k) % (getBbHeight() + 2);
            sl.sendParticles(to == 1 ? CRIMSON : to == 2 ? VIOLET : ASH, c.x + Math.cos(a) * r, c.y + y, c.z + Math.sin(a) * r, 1, 0, 0.05, 0, 0);
        }
        if (to == 3) {
            sl.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 5, c.z, 8, 4, 4, 4, 0.03);
            sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 6, c.z, 3, 5, 4, 5, 0.02);
        }
        if (cutTick % 20 == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 4f, 0.7f);
        if (cutTick == 1) {
            sound(SoundEvents.WITHER_SPAWN, 3f, 0.6f);
            sl.setWeatherParameters(0, 6000, true, true);
        }
        if (cutTick % 80 == 1) {
            for (ServerPlayer p : nearbyPlayers()) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false));
        }
        if (cutTick % 25 == 0) lightning(sl, c.add(random.nextInt(24) - 12, 0, random.nextInt(24) - 12), true);

        // dialogue timeline
        switch (to) {
            case 1 -> {
                if (cutTick == 5) broadcast("§7[แกะ]§f ...เจ้าเคยลูบหัวข้า เคยเล่นกับข้า ข้าเชื่อใจเจ้ามาตลอด");
                if (cutTick == 45) broadcast("§7[แกะ]§f แต่เจ้าฆ่าข้า... สิบครั้ง... สิบครั้งเต็มๆ!");
                if (cutTick == 85) broadcast("§c§l[อยากยิ่งใหญ่]§f ข้า... จะไม่ทนอีกต่อไป!!");
                if (cutTick == 115) {
                    broadcast("§4§l[ผู้ยิ่งใหญ่ที่ถูกลืม]§f ข้าคือผู้พิทักษ์แห่งป่าโบราณ... จงชดใช้เสียเถอะ!");
                    title("§4§l☠ ผู้ยิ่งใหญ่ที่ถูกลืม ☠", "§7ความไว้ใจที่แตกสลาย กลายเป็นความแค้น");
                    sound(SoundEvents.ENDER_DRAGON_GROWL, 3f, 0.7f);
                    lightning(sl, c, true);
                }
            }
            case 2 -> {
                if (cutTick == 5) broadcast("§4[ผู้ยิ่งใหญ่ที่ถูกลืม]§f ร่างนี้... ไม่เพียงพอจะแบกรับความแค้นของข้าอีกแล้ว!");
                if (cutTick == 60) broadcast("§5[ผู้ยิ่งใหญ่ที่ถูกลืม]§f ป่าทั้งผืน จงตื่นขึ้น... ตื่นมารับใช้ข้า!");
                if (cutTick == 115) {
                    broadcast("§d§l[ผู้พิทักษ์โบราณ]§f จงเห็นร่างในตำนานของข้า... แล้วสิ้นหวังเสีย!");
                    title("§5§l⚔ ผู้พิทักษ์โบราณ ⚔", "§7แกะในตำนาน ผู้ใหญ่กว่ามังกร");
                    sound(SoundEvents.ENDER_DRAGON_GROWL, 4f, 0.5f);
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 3, c.z, 5, 4, 3, 4, 0);
                }
            }
            default -> {
                if (cutTick == 5) broadcast("§5[ผู้พิทักษ์โบราณ]§f ...เจ้ายังยืนอยู่ได้อีกหรือ");
                if (cutTick == 65) broadcast("§f[ผู้พิทักษ์โบราณ]§7 ข้าเฝ้าป่านี้มานับพันปี... ก่อนชื่อของเจ้าจะถูกจารึกเสียอีก");
                if (cutTick == 130) broadcast("§f[ผู้พิทักษ์โบราณ]§e ดวงจันทร์ เมฆา และมือทั้งสิบสองของข้า... จงเป็นพยาน!");
                if (cutTick == 195) {
                    broadcast("§f§l[ผู้พิทักษ์โบราณ]§c ข้าคือผู้ยิ่งใหญ่ที่ถูกลืม... บัดนี้ ข้าจะถูกจดจำไปชั่วนิรันดร์!!");
                    title("§f§l❖ ผู้พิทักษ์โบราณ ❖", "§b ร่างที่แท้จริง · มือทั้งสิบสอง");
                    sound(SoundEvents.ENDER_DRAGON_GROWL, 5f, 0.4f);
                    sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 5f, 0.5f);
                }
            }
        }

        if (cutTick >= len) finishCutscene(sl, to);
    }

    private void finishCutscene(ServerLevel sl, int to) {
        Vec3 c = position();
        cutsceneTo = 0;
        cutTick = 0;
        entityData.set(TRANSFORM, 0);
        double lift = (to == 2 ? 1.0 : to == 3 ? 4.0 : 0.0);
        setPhase(to);
        setPos(c.x, c.y + lift, c.z);
        attackCooldown = 50;
        sinceHurt = 0;
        sound(SoundEvents.GENERIC_EXPLODE, 4f, 0.5f);
        for (int r = 3; r <= 24; r += 3) ring(sl, to == 3 ? ASH : VIOLET, c, r, r * 4, 0.5);
        sl.sendParticles(ParticleTypes.FLASH, c.x, c.y + 3, c.z, 3, 1, 1, 1, 0);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 3, c.z, 4, 3, 3, 3, 0);
        for (LivingEntity e : enemies(24)) {
            hit(e, 14f);
            push(e, 2.4, 0.8);
        }
        updateBar();
    }

    // ---------------------------------------------------------------- death (impact ending)
    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(level() instanceof ServerLevel sl)) return;
        bossEvent.setProgress(0f);
        Vec3 c = position();
        double h = getBbHeight() * 0.6;

        for (int k = 0; k < 4; k++) {
            double a = deathTime * 0.35 + k * 1.57;
            double r = 2 + (deathTime / (double) DEATH_LEN) * 6;
            sl.sendParticles(GOLD, c.x + Math.cos(a) * r, c.y + (deathTime * 0.12) % (h + 4), c.z + Math.sin(a) * r, 1, 0, 0.1, 0, 0);
        }
        sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y + h, c.z, 4, 2, h * 0.5, 2, 0.1);
        sl.sendParticles(ParticleTypes.SOUL, c.x, c.y + h, c.z, 3, 2, h * 0.4, 2, 0.05);
        if (deathTime % 15 == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 4f, 0.6f);
        if (deathTime % 30 == 0) lightning(sl, c.add(random.nextInt(20) - 10, 0, random.nextInt(20) - 10), true);

        if (deathTime == 2) broadcast("§f§l[ผู้พิทักษ์โบราณ]§7 ...ข้าแพ้แล้วสินะ");
        if (deathTime == 60) broadcast("§f§l[ผู้พิทักษ์โบราณ]§7 ข้าไม่ได้โกรธเพราะความตายของข้า... แต่โกรธเพราะความไว้ใจที่ถูกทำลาย");
        if (deathTime == 120) broadcast("§f§l[ผู้พิทักษ์โบราณ]§e เจ้าได้พิสูจน์ความแข็งแกร่งแล้ว... รับพลังของข้าไปเถิด ผู้ที่ถูกเลือก");
        if (deathTime == 175) {
            sound(SoundEvents.ENDER_DRAGON_DEATH, 5f, 0.6f);
            sound(SoundEvents.GENERIC_EXPLODE, 5f, 0.4f);
            sl.sendParticles(ParticleTypes.FLASH, c.x, c.y + h, c.z, 5, 1, 1, 1, 0);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + h, c.z, 10, 5, 4, 5, 0);
            for (int r = 3; r <= 30; r += 3) ring(sl, GOLD, c, r, r * 5, 0.5);
            title("§6§l✦ ผู้พิทักษ์ได้หลับใหลอีกครั้ง ✦", "§7ป่าโบราณสงบลงแล้ว...");
        }
        if (deathTime >= DEATH_LEN) {
            dropReward(sl, ModItems.JUDGMENT.get());
            dropReward(sl, ModItems.CHOSEN_SWORD.get());
            dropReward(sl, ModItems.CHOSEN_BOW.get());
            ExperienceOrb.award(sl, c, 8000);
            if (getServer() != null) GreatManager.onBossDefeated(getServer());
            this.remove(RemovalReason.KILLED);
        }
    }

    private void dropReward(ServerLevel sl, Item item) {
        ItemEntity ie = spawnAtLocation(new ItemStack(item));
        if (ie != null) {
            ie.setGlowingTag(true);
            ie.setInvulnerable(true);
            ie.setDeltaMovement((random.nextDouble() - 0.5) * 0.4, 0.5, (random.nextDouble() - 0.5) * 0.4);
        }
    }
}
