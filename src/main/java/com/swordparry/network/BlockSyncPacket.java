package com.swordparry.network;

import com.swordparry.client.ClientParryState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes cercanos: esta entidad esta (o deja de estar) en guardia. */
public class BlockSyncPacket {
    private final int entityId;
    private final boolean blocking;

    public BlockSyncPacket(int entityId, boolean blocking) {
        this.entityId = entityId;
        this.blocking = blocking;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBoolean(blocking);
    }

    public static BlockSyncPacket decode(FriendlyByteBuf buf) {
        return new BlockSyncPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(BlockSyncPacket msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientParryState.setBlocking(msg.entityId, msg.blocking)));
        ctx.setPacketHandled(true);
    }
}
