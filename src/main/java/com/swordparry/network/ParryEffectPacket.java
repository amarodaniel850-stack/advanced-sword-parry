package com.swordparry.network;

import com.swordparry.client.ClientParryState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> jugador: PERFECT (parry perfecto), CLASH (choque comun) o LOCK (guardia bloqueada N ticks). */
public class ParryEffectPacket {
    public static final byte PERFECT = 0;
    public static final byte CLASH = 1;
    public static final byte LOCK = 2;

    private final byte type;
    private final int value;

    public ParryEffectPacket(byte type, int value) {
        this.type = type;
        this.value = value;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(type);
        buf.writeVarInt(value);
    }

    public static ParryEffectPacket decode(FriendlyByteBuf buf) {
        return new ParryEffectPacket(buf.readByte(), buf.readVarInt());
    }

    public static void handle(ParryEffectPacket msg, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientParryState.onEffect(msg.type, msg.value)));
        ctx.setPacketHandled(true);
    }
}
