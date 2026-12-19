package org.agmas.redpriest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 服务端 → 可怜者客户端：进入幻视（其他所有玩家面向自己），持续 durationTicks。 */
public record RedPriestHallucinationS2CPacket(int durationTicks) implements CustomPacketPayload {

    public static final Type<RedPriestHallucinationS2CPacket> ID = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RedPriestAddon.MOD_ID, "red_priest_hallucination"));
    public static final StreamCodec<FriendlyByteBuf, RedPriestHallucinationS2CPacket> CODEC = StreamCodec.of(
            (buf, v) -> buf.writeInt(v.durationTicks),
            buf -> new RedPriestHallucinationS2CPacket(buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
