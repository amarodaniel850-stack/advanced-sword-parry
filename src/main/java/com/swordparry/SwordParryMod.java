package com.swordparry;

import com.swordparry.config.ParryConfig;
import com.swordparry.network.ModNetwork;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SwordParryMod.MODID)
public class SwordParryMod {
    public static final String MODID = "swordparry";

    public SwordParryMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModParticles.PARTICLES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ParryConfig.register();
        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
