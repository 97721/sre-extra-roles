package org.agmas.crimsoncount;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 血月时刻开关（S2C）：服务端在血月触发时广播给所有玩家，客户端据此渲染红色滤镜与红色雾。
 */
public record BloodMoonStateS2CPacket(boolean active) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<BloodMoonStateS2CPacket> ID =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CrimsonCount.MOD_ID, "blood_moon_state"));
    public static final StreamCodec<FriendlyByteBuf, BloodMoonStateS2CPacket> CODEC = StreamCodec.ofMember(
            (packet, buf) -> buf.writeBoolean(packet.active()),
            buf -> new BloodMoonStateS2CPacket(buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
