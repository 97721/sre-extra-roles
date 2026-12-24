package org.agmas.extraroles;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import org.agmas.extraroles.roulette.RouletteDevilRole;

/**
 * 扩展模组新增的药水效果。
 *
 * <p>轮盘恶魔的“恶魔语音”只在客户端语音插件里改变说话者的音高；
 * 本体 {@code VoiceEffectSync} 不认识这个效果，因此由本模组每 10 tick
 * 把效果以隐藏方式同步给同世界的所有客户端。</p>
 */
public final class ExtraRolesEffects {

    public static final Holder<MobEffect> ROULETTE_DEVIL_VOICE = register("roulette_devil_voice",
            new MobEffect(MobEffectCategory.NEUTRAL, 0x384B89) {
            });

    private ExtraRolesEffects() {
    }

    private static Holder<MobEffect> register(String id, MobEffect effect) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, ExtraRolesAddon.id(id), effect);
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(ExtraRolesEffects::sync);
    }

    private static void sync(MinecraftServer server) {
        if (server.overworld().getGameTime() % 10 != 0) {
            return;
        }
        for (ServerPlayer speaker : server.getPlayerList().getPlayers()) {
            MobEffectInstance effect = speaker.getEffect(ROULETTE_DEVIL_VOICE);
            if (effect == null) {
                continue;
            }
            MobEffectInstance hidden = new MobEffectInstance(ROULETTE_DEVIL_VOICE, 30, 0, false, false, false);
            ClientboundUpdateMobEffectPacket packet = new ClientboundUpdateMobEffectPacket(
                    speaker.getId(), hidden, false);
            for (ServerPlayer viewer : speaker.serverLevel().players()) {
                viewer.connection.send(packet);
            }
        }
    }
}
