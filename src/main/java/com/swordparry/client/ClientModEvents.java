package com.swordparry.client;

import com.swordparry.ModParticles;
import com.swordparry.SwordParryMod;
import com.swordparry.client.particle.ImpactFlashParticle;
import com.swordparry.client.particle.SparkParticle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SwordParryMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.GOLDEN_SPARK.get(), SparkParticle.GoldProvider::new);
        event.registerSpriteSet(ModParticles.ORANGE_SPARK.get(), SparkParticle.OrangeProvider::new);
        event.registerSpriteSet(ModParticles.IMPACT_FLASH.get(), ImpactFlashParticle.Provider::new);
    }
}
