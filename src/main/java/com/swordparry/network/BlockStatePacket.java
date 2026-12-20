package com.swordparry.network;

import com.swordparry.parry.ParryManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: el jugador mantiene (o suelta) el boton derecho con una espada. */
public class BlockStatePacket {
    private final boolean blocking;

    public BlockStatePacket(boolean blocking) {
        this.blocking = blocking;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(blocking);
    }

    public static BlockStatePacket decode(FriendlyByteBuf buf) {
        return new BlockStatePacket(buf.readBoolean());
    }

    public static void handle(BlockStatePacket msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender != null) {
                ParryManager.setBlocking(sender, msg.blocking);
            }
        });
        ctx.setPacketHandled(true);
    }
}
