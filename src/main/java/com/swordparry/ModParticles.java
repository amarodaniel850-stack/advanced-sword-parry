package com.swordparry;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, SwordParryMod.MODID);

    public static final RegistryObject<SimpleParticleType> GOLDEN_SPARK =
            PARTICLES.register("golden_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> ORANGE_SPARK =
            PARTICLES.register("orange_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> IMPACT_FLASH =
            PARTICLES.register("impact_flash", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
