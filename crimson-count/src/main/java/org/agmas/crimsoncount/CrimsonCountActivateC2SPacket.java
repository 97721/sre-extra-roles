package org.agmas.crimsoncount;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 深红伯爵按 G：使用当前形态（吸食或变身）。
 */
public record CrimsonCountActivateC2SPacket() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<CrimsonCountActivateC2SPacket> ID =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CrimsonCount.MOD_ID, "crimson_count_activate"));
    public static final StreamCodec<FriendlyByteBuf, CrimsonCountActivateC2SPacket> CODEC =
            StreamCodec.unit(new CrimsonCountActivateC2SPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
