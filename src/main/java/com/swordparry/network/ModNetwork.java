package com.swordparry.network;

import com.swordparry.SwordParryMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SwordParryMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private ModNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, BlockStatePacket.class, BlockStatePacket::encode, BlockStatePacket::decode, BlockStatePacket::handle);
        CHANNEL.registerMessage(id++, BlockSyncPacket.class, BlockSyncPacket::encode, BlockSyncPacket::decode, BlockSyncPacket::handle);
        CHANNEL.registerMessage(id++, ParryEffectPacket.class, ParryEffectPacket::encode, ParryEffectPacket::decode, ParryEffectPacket::handle);
    }
}
