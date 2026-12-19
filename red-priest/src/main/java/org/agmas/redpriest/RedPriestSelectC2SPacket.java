package org.agmas.redpriest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** 绾㈢キ鍙稿湪鑳屽寘澶村儚 UI 涓€変腑鐨勭帺瀹讹細绗竴鎶€鑳?鏍囪鍙€滆€咃紝绗簩鎶€鑳?缁堟瀬鎴樹簤鍑绘潃銆?*/
public record RedPriestSelectC2SPacket(UUID target) implements CustomPacketPayload {

    public static final Type<RedPriestSelectC2SPacket> ID = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RedPriestAddon.MOD_ID, "red_priest_select"));
    public static final StreamCodec<FriendlyByteBuf, RedPriestSelectC2SPacket> CODEC = StreamCodec.of(
            (buf, v) -> buf.writeUUID(v.target), buf -> new RedPriestSelectC2SPacket(buf.readUUID()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
