package com.swordparry.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import org.apache.commons.lang3.tuple.Pair;

public final class ParryConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        Pair<Common, ForgeConfigSpec> c = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON = c.getLeft();
        COMMON_SPEC = c.getRight();
        Pair<Client, ForgeConfigSpec> cl = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT = cl.getLeft();
        CLIENT_SPEC = cl.getRight();
    }

    private ParryConfig() {}

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, COMMON_SPEC, "swordparry-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC, "swordparry-client.toml");
    }

    public static class Common {
        public final ForgeConfigSpec.IntValue parryWindowTicks;
        public final ForgeConfigSpec.IntValue repressDelayTicks;
        public final ForgeConfigSpec.DoubleValue frontalAngle;
        public final ForgeConfigSpec.DoubleValue knockbackStrength;
        public final ForgeConfigSpec.IntValue stunTicks;
        public final ForgeConfigSpec.BooleanValue reflectProjectiles;
        public final ForgeConfigSpec.IntValue strengthTicks;
        public final ForgeConfigSpec.IntValue strengthMaxLevel;

        public final ForgeConfigSpec.DoubleValue imperfectReduction;
        public final ForgeConfigSpec.DoubleValue imperfectKnockback;
        public final ForgeConfigSpec.IntValue imperfectLimit;
        public final ForgeConfigSpec.IntValue lockTicks;
        public final ForgeConfigSpec.IntValue imperfectResetTicks;
        public final ForgeConfigSpec.BooleanValue damageSwordOnImperfect;

        Common(ForgeConfigSpec.Builder b) {
            b.push("perfectParry");
            parryWindowTicks = b.comment("Ventana de parry perfecto al pulsar el bloqueo (20 ticks = 1 s). 7 = 0.35 s")
                    .defineInRange("parryWindowTicks", 7, 1, 40);
            repressDelayTicks = b.comment("Ticks minimos entre pulsaciones para obtener una nueva ventana. 0 = sin cooldown")
                    .defineInRange("repressDelayTicks", 0, 0, 100);
            frontalAngle = b.comment("Cono frontal (grados) en el que se aceptan ataques")
                    .defineInRange("frontalAngle", 120.0D, 30.0D, 360.0D);
            knockbackStrength = b.comment("Retroceso al atacante tras un parry perfecto")
                    .defineInRange("knockbackStrength", 0.8D, 0.0D, 3.0D);
            stunTicks = b.comment("Aturdimiento (ticks) del atacante tras un parry perfecto")
                    .defineInRange("stunTicks", 15, 0, 100);
            reflectProjectiles = b.comment("Devolver los proyectiles parados")
                    .define("reflectProjectiles", true);
            strengthTicks = b.comment("Duracion del efecto Fuerza tras un parry perfecto (0 = desactivado)")
                    .defineInRange("strengthTicks", 160, 0, 2400);
            strengthMaxLevel = b.comment("Nivel maximo de Fuerza acumulable con parrys perfectos seguidos")
                    .defineInRange("strengthMaxLevel", 3, 1, 5);
            b.pop();

            b.push("imperfectParry");
            imperfectReduction = b.comment("Reduccion de dano del choque comun (0.5 = 50%)")
                    .defineInRange("imperfectReduction", 0.5D, 0.0D, 1.0D);
            imperfectKnockback = b.comment("Retroceso al atacante en un choque comun")
                    .defineInRange("imperfectKnockback", 0.35D, 0.0D, 3.0D);
            imperfectLimit = b.comment("Choques comunes seguidos antes de bloquear la guardia")
                    .defineInRange("imperfectLimit", 4, 1, 20);
            lockTicks = b.comment("Cooldown de guardia al alcanzar el limite. 30 = 1.5 s")
                    .defineInRange("lockTicks", 30, 0, 200);
            imperfectResetTicks = b.comment("Ticks sin choques comunes tras los que el contador vuelve a 0")
                    .defineInRange("imperfectResetTicks", 60, 1, 400);
            damageSwordOnImperfect = b.comment("El choque comun gasta 1 de durabilidad")
                    .define("damageSwordOnImperfect", true);
            b.pop();
        }
    }

    public static class Client {
        public final ForgeConfigSpec.IntValue goldSparkCount;
        public final ForgeConfigSpec.IntValue orangeSparkCount;
        public final ForgeConfigSpec.IntValue clashSparkCount;
        public final ForgeConfigSpec.DoubleValue goldSparkGravity;
        public final ForgeConfigSpec.DoubleValue orangeSparkGravity;
        public final ForgeConfigSpec.BooleanValue handAnimation;
        public final ForgeConfigSpec.BooleanValue screenFlash;
        public final ForgeConfigSpec.BooleanValue fovKick;
        public final ForgeConfigSpec.BooleanValue firstPersonModelCompat;

        Client(ForgeConfigSpec.Builder b) {
            b.push("particles");
            goldSparkCount = b.comment("Chispas doradas por parry perfecto").defineInRange("goldSparkCount", 14, 0, 60);
            orangeSparkCount = b.comment("Chispas anaranjadas por parry perfecto").defineInRange("orangeSparkCount", 9, 0, 40);
            clashSparkCount = b.comment("Chispas por choque comun").defineInRange("clashSparkCount", 5, 0, 30);
            goldSparkGravity = b.comment("Gravedad de las chispas doradas").defineInRange("goldSparkGravity", 0.3D, -1.0D, 2.0D);
            orangeSparkGravity = b.comment("Gravedad de las chispas anaranjadas").defineInRange("orangeSparkGravity", 0.5D, -1.0D, 2.0D);
            b.pop();
            b.push("effects");
            handAnimation = b.comment("Animacion de la espada en primera persona").define("handAnimation", true);
            screenFlash = b.comment("Tinte dorado breve tras un parry perfecto").define("screenFlash", true);
            fovKick = b.comment("Golpe de FOV tras un parry").define("fovKick", true);
            firstPersonModelCompat = b.comment("Si First Person Model esta instalado, no tocar la mano vanilla (el brazo se anima en el cuerpo)")
                    .define("firstPersonModelCompat", true);
            b.pop();
        }
    }
}
