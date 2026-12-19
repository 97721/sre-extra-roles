package org.agmas.redpriest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 绾㈢キ鍙告寜 Y 鍒囨崲鎶€鑳斤紙0锛夛紝鎸?G 鍙戝姩褰撳墠鎶€鑳斤紙1锛夈€?*/
public record RedPriestSkillC2SPacket(int action) implements CustomPacketPayload {

    public static final Type<RedPriestSkillC2SPacket> ID = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RedPriestAddon.MOD_ID, "red_priest_skill"));
    public static final StreamCodec<FriendlyByteBuf, RedPriestSkillC2SPacket> CODEC = StreamCodec.of(
            (buf, v) -> buf.writeInt(v.action), buf -> new RedPriestSkillC2SPacket(buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
