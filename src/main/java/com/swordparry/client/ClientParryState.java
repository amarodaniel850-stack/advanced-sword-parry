package com.swordparry.client;

import com.swordparry.network.ParryEffectPacket;
import net.minecraft.util.Mth;

import java.util.HashSet;
import java.util.Set;

/** Estado y animaciones del lado cliente. */
public final class ClientParryState {
    public static final int PARRY_DURATION = 9;

    private static final Set<Integer> BLOCKING = new HashSet<>();

    /** El jugador local mantiene el click derecho con una espada. */
    public static boolean localWant;
    public static float blockAnim;
    public static float prevBlockAnim;
    /** Ticks restantes de guardia bloqueada (tras 4 choques comunes). */
    public static int lockTicks;

    private static int animAge = -1;
    private static float animScale = 1.0F;

    private ClientParryState() {}

    public static void setBlocking(int entityId, boolean blocking) {
        if (blocking) {
            BLOCKING.add(entityId);
        } else {
            BLOCKING.remove(entityId);
        }
    }

    public static boolean isBlocking(int entityId) {
        return BLOCKING.contains(entityId);
    }

    public static void clear() {
        BLOCKING.clear();
        localWant = false;
        blockAnim = 0.0F;
        prevBlockAnim = 0.0F;
        lockTicks = 0;
        animAge = -1;
    }

    public static void onEffect(byte type, int value) {
        switch (type) {
            case ParryEffectPacket.PERFECT -> {
                animAge = 0;
                animScale = 1.0F;
            }
            case ParryEffectPacket.CLASH -> {
                if (animAge < 0 || animScale < 1.0F) {
                    animAge = 0;
                    animScale = 0.4F;
                }
            }
            case ParryEffectPacket.LOCK -> lockTicks = value;
            default -> { }
        }
    }

    public static void tick() {
        prevBlockAnim = blockAnim;
        blockAnim = Mth.clamp(blockAnim + (localWant ? 0.34F : -0.25F), 0.0F, 1.0F);
        if (animAge >= 0 && ++animAge >= PARRY_DURATION) {
            animAge = -1;
        }
        if (lockTicks > 0) {
            lockTicks--;
        }
    }

    /** 0..1 lineal desde el impacto, o -1 si no hay animacion. */
    public static float animRaw(float partialTick) {
        if (animAge < 0) {
            return -1.0F;
        }
        return Mth.clamp((animAge + partialTick) / PARRY_DURATION, 0.0F, 1.0F);
    }

    /** Pulso 0..1..0 (subida rapida, bajada suave), escalado segun parry perfecto o choque comun. */
    public static float animPulse(float partialTick) {
        float t = animRaw(partialTick);
        if (t < 0.0F) {
            return 0.0F;
        }
        float k = t < 0.3F ? t / 0.3F : 1.0F - (t - 0.3F) / 0.7F;
        return k * k * (3.0F - 2.0F * k) * animScale;
    }

    /** El flash dorado y el golpe de FOV fuerte solo ocurren en el parry perfecto. */
    public static boolean isPerfectAnim() {
        return animAge >= 0 && animScale >= 1.0F;
    }
}
