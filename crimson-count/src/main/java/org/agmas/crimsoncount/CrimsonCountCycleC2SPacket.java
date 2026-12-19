package org.agmas.crimsoncount;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 深红伯爵按 Y：在「吸食 / 狼 / 蝙蝠 / 蜘蛛」间切换形态。
 */
public record CrimsonCountCycleC2SPacket() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<CrimsonCountCycleC2SPacket> ID =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CrimsonCount.MOD_ID, "crimson_count_cycle"));
    public static final StreamCodec<FriendlyByteBuf, CrimsonCountCycleC2SPacket> CODEC =
            StreamCodec.unit(new CrimsonCountCycleC2SPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
