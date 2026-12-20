package com.swordparry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, SwordParryMod.MODID);

    public static final RegistryObject<SoundEvent> PARRY_CLASH = SOUNDS.register("parry_clash",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(SwordParryMod.MODID, "parry_clash")));

    private ModSounds() {}
}
