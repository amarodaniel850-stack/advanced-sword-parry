package com.swordparry.parry;

import com.swordparry.ModParticles;
import com.swordparry.ModSounds;
import com.swordparry.config.ParryConfig;
import com.swordparry.network.BlockSyncPacket;
import com.swordparry.network.ModNetwork;
import com.swordparry.network.ParryEffectPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Logica del parry en el SERVIDOR (autoritativa).
 * Solo se itera sobre jugadores en guardia y sobre las pocas tareas diferidas.
 */
public final class ParryManager {

    public static final class ParryData {
        public boolean blocking;
        /** Parry perfecto valido mientras gameTime < windowEnd. */
        public long windowEnd;
        public long lastPressTick = Long.MIN_VALUE / 2;
        /** La guardia esta bloqueada hasta este tick. */
        public long lockedUntil;
        public int imperfectCount;
        public long lastImperfectTick = Long.MIN_VALUE / 2;
    }

    private static final class Task {
        int delay;
        final Runnable action;

        Task(int delay, Runnable action) {
            this.delay = delay;
            this.action = action;
        }
    }

    private static final Map<UUID, ParryData> DATA = new HashMap<>();
    private static final Set<UUID> ACTIVE = new HashSet<>();
    private static final List<Task> TASKS = new ArrayList<>();

    private ParryManager() {}

    public static ParryData get(ServerPlayer player) {
        return DATA.get(player.getUUID());
    }

    public static boolean canBlock(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isUsingItem() && !p.isFallFlying()
                && ParryUtil.isSword(p.getMainHandItem());
    }

    // ------------------------------------------------------------------ estado de guardia

    public static void setBlocking(ServerPlayer p, boolean want) {
        UUID id = p.getUUID();
        ParryData d = want ? DATA.computeIfAbsent(id, k -> new ParryData()) : DATA.get(id);
        if (d == null) {
            return;
        }
        long now = p.level().getGameTime();
        if (want && (now < d.lockedUntil || !canBlock(p))) {
            want = false;
        }
        if (want) {
            if (d.blocking) {
                return;
            }
            d.blocking = true;
            int delay = ParryConfig.COMMON.repressDelayTicks.get();
            boolean windowAllowed = delay <= 0 || now - d.lastPressTick >= delay;
            d.lastPressTick = now;
            d.windowEnd = windowAllowed ? now + ParryConfig.COMMON.parryWindowTicks.get() : 0L;
            ACTIVE.add(id);
            sync(p, true);
        } else if (d.blocking) {
            d.blocking = false;
            ACTIVE.remove(id);
            sync(p, false);
        }
    }

    public static void forget(ServerPlayer p) {
        DATA.remove(p.getUUID());
        ACTIVE.remove(p.getUUID());
    }

    private static void sync(ServerPlayer p, boolean blocking) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new BlockSyncPacket(p.getId(), blocking));
    }

    // ------------------------------------------------------------------ tick

    public static void schedule(int ticks, Runnable action) {
        TASKS.add(new Task(Math.max(1, ticks), action));
    }

    public static void serverTick(MinecraftServer server) {
        if (!TASKS.isEmpty()) {
            List<Runnable> due = null;
            Iterator<Task> it = TASKS.iterator();
            while (it.hasNext()) {
                Task t = it.next();
                if (--t.delay <= 0) {
                    it.remove();
                    if (due == null) {
                        due = new ArrayList<>();
                    }
                    due.add(t.action);
                }
            }
            if (due != null) {
                for (Runnable r : due) {
                    r.run();
                }
            }
        }
        if (!ACTIVE.isEmpty()) {
            Iterator<UUID> it = ACTIVE.iterator();
            while (it.hasNext()) {
                UUID id = it.next();
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp == null || !canBlock(sp)) {
                    it.remove();
                    ParryData d = DATA.get(id);
                    if (d != null) {
                        d.blocking = false;
                    }
                    if (sp != null) {
                        sync(sp, false);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ validacion de ataques

    public static boolean isParryable(ServerPlayer p, DamageSource src) {
        Entity direct = src.getDirectEntity();
        if (direct == null || direct == p) {
            return false;
        }
        if (src.is(DamageTypeTags.BYPASSES_SHIELD) || src.is(DamageTypeTags.IS_EXPLOSION)
                || src.is(DamageTypes.THORNS) || src.is(DamageTypes.INDIRECT_MAGIC)) {
            return false;
        }
        if (!(direct instanceof LivingEntity) && !(direct instanceof Projectile)) {
            return false;
        }
        return isFrontal(p, direct.position());
    }

    private static boolean isFrontal(Player p, Vec3 from) {
        Vec3 to = from.subtract(p.position());
        double lenSq = to.x * to.x + to.z * to.z;
        if (lenSq < 1.0E-4D) {
            return true;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, p.getYRot());
        double dot = (look.x * to.x + look.z * to.z) / Math.sqrt(lenSq);
        double min = Math.cos(Math.toRadians(ParryConfig.COMMON.frontalAngle.get() / 2.0D));
        return dot >= min;
    }

    /** Punto de contacto delante del jugador, a la altura de la espada. */
    private static Vec3 contactPoint(ServerPlayer p, Entity direct) {
        Vec3 dir = new Vec3(direct.getX() - p.getX(), 0.0D, direct.getZ() - p.getZ());
        dir = dir.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, p.getYRot()) : dir.normalize();
        return new Vec3(p.getX() + dir.x * 0.85D, p.getEyeY() - 0.35D, p.getZ() + dir.z * 0.85D);
    }

    // ------------------------------------------------------------------ parry perfecto

    public static void performParry(ServerPlayer p, DamageSource src, ParryData d) {
        d.windowEnd = 0L;
        d.imperfectCount = 0;
        Entity direct = src.getDirectEntity();
        if (direct == null) {
            return;
        }
        ServerLevel level = p.serverLevel();
        Vec3 c = contactPoint(p, direct);

        level.playSound(null, c.x, c.y, c.z, ModSounds.PARRY_CLASH.get(), SoundSource.PLAYERS,
                1.0F, 0.92F + p.getRandom().nextFloat() * 0.2F);

        int gold = ParryConfig.CLIENT.goldSparkCount.get();
        int orange = ParryConfig.CLIENT.orangeSparkCount.get();
        level.sendParticles(ModParticles.IMPACT_FLASH.get(), c.x, c.y, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        if (gold > 0) {
            level.sendParticles(ModParticles.GOLDEN_SPARK.get(), c.x, c.y, c.z, gold, 0.06D, 0.06D, 0.06D, 0.2D);
        }
        if (orange > 0) {
            level.sendParticles(ModParticles.ORANGE_SPARK.get(), c.x, c.y, c.z, orange, 0.05D, 0.05D, 0.05D, 0.2D);
        }

        p.swing(InteractionHand.MAIN_HAND, true);

        if (direct instanceof LivingEntity attacker) {
            stunAttacker(p, attacker);
        } else if (direct instanceof Projectile projectile && ParryConfig.COMMON.reflectProjectiles.get()) {
            reflect(p, projectile);
        }

        grantStrength(p);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new ParryEffectPacket(ParryEffectPacket.PERFECT, 0));
    }

    private static void grantStrength(ServerPlayer p) {
        int ticks = ParryConfig.COMMON.strengthTicks.get();
        if (ticks <= 0) {
            return;
        }
        int max = ParryConfig.COMMON.strengthMaxLevel.get();
        MobEffectInstance cur = p.getEffect(MobEffects.DAMAGE_BOOST);
        int amp = cur == null ? 0 : Math.min(max - 1, cur.getAmplifier() + 1);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, amp, false, true, true));
    }

    private static void stunAttacker(ServerPlayer p, LivingEntity attacker) {
        double strength = ParryConfig.COMMON.knockbackStrength.get();
        if (strength > 0.0D) {
            attacker.knockback(strength, p.getX() - attacker.getX(), p.getZ() - attacker.getZ());
            attacker.hurtMarked = true;
        }
        int stun = ParryConfig.COMMON.stunTicks.get();
        if (stun > 0) {
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, stun, 5, false, false, true));
        }
        attacker.stopUsingItem();
        if (attacker instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        if (attacker instanceof Player other) {
            other.resetAttackStrengthTicker();
        }
    }

    private static void reflect(ServerPlayer p, Projectile projectile) {
        Vec3 look = p.getLookAngle();
        double speed = Math.min(3.0D, Math.max(0.9D, projectile.getDeltaMovement().length()));
        // la flecha termina su rebote vanilla en este tick; se refleja en el siguiente
        schedule(1, () -> {
            if (!projectile.isRemoved()) {
                projectile.setOwner(p);
                projectile.shoot(look.x, look.y, look.z, (float) speed, 0.0F);
                projectile.hurtMarked = true;
            }
        });
    }

    // ------------------------------------------------------------------ parry imperfecto (choque comun)

    public static void performImperfect(ServerPlayer p, DamageSource src, ParryData d) {
        long now = p.level().getGameTime();
        ServerLevel level = p.serverLevel();
        Entity direct = src.getDirectEntity();

        if (now - d.lastImperfectTick > ParryConfig.COMMON.imperfectResetTicks.get()) {
            d.imperfectCount = 0;
        }
        d.lastImperfectTick = now;

        if (direct != null) {
            Vec3 c = contactPoint(p, direct);
            level.playSound(null, c.x, c.y, c.z, ModSounds.PARRY_CLASH.get(), SoundSource.PLAYERS,
                    0.5F, 1.2F + p.getRandom().nextFloat() * 0.2F);
            int n = ParryConfig.CLIENT.clashSparkCount.get();
            if (n > 0) {
                level.sendParticles(ModParticles.GOLDEN_SPARK.get(), c.x, c.y, c.z, n, 0.05D, 0.05D, 0.05D, 0.2D);
                level.sendParticles(ModParticles.ORANGE_SPARK.get(), c.x, c.y, c.z, Math.max(1, n / 3), 0.05D, 0.05D, 0.05D, 0.2D);
            }
            double kb = ParryConfig.COMMON.imperfectKnockback.get();
            if (kb > 0.0D && direct instanceof LivingEntity attacker) {
                attacker.knockback(kb, p.getX() - attacker.getX(), p.getZ() - attacker.getZ());
                attacker.hurtMarked = true;
            }
        }

        if (ParryConfig.COMMON.damageSwordOnImperfect.get()) {
            ItemStack sword = p.getMainHandItem();
            sword.hurtAndBreak(1, p, pl -> pl.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        }

        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                new ParryEffectPacket(ParryEffectPacket.CLASH, 0));

        d.imperfectCount++;
        if (d.imperfectCount >= ParryConfig.COMMON.imperfectLimit.get()) {
            int lock = ParryConfig.COMMON.lockTicks.get();
            d.imperfectCount = 0;
            if (lock > 0) {
                d.lockedUntil = now + lock;
                setBlocking(p, false);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BREAK,
                        SoundSource.PLAYERS, 0.7F, 1.3F);
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                        new ParryEffectPacket(ParryEffectPacket.LOCK, lock));
            }
        }
    }
}
