package org.agmas.extraroles.mixin.client;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;
import org.agmas.extraroles.ExtraRolesEffects;
import org.agmas.noellesroles.voice.VoiceEffectsOpenALPlugin;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 给“恶魔语音”叠加 0.85 的音高倍率。
 *
 * <p>不直接引用 Voicechat API：在 {@code onOpenALSound} 内重定向
 * {@code Level#getPlayerByUUID} 记下说话者，再重定向唯一的
 * {@code AL10.alSourcef} 调用修改音高。其他语音效果（重金/易容）的倍率
 * 仍由本体插件先算好，这里只做乘法。</p>
 */
@Mixin(VoiceEffectsOpenALPlugin.class)
public abstract class DevilVoicePitchMixin {
    @Unique
    private static final ThreadLocal<Player> EXTRA_ROLES_DEVIL_SPEAKER = new ThreadLocal<>();

    @Redirect(method = "onOpenALSound",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getPlayerByUUID(Ljava/util/UUID;)Lnet/minecraft/world/entity/player/Player;"))
    private Player extra$captureDevilSpeaker(Level level, UUID id) {
        Player player = level.getPlayerByUUID(id);
        EXTRA_ROLES_DEVIL_SPEAKER.set(player);
        return player;
    }

    @Redirect(method = "onOpenALSound",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/AL10;alSourcef(IIF)V"))
    private void extra$applyDevilPitch(int source, int param, float value) {
        Player speaker = EXTRA_ROLES_DEVIL_SPEAKER.get();
        EXTRA_ROLES_DEVIL_SPEAKER.remove();
        if (speaker != null && speaker.hasEffect(ExtraRolesEffects.ROULETTE_DEVIL_VOICE)
                && param == AL10.AL_PITCH) {
            value = Mth.clamp(value * 0.85F, 0.4F, 2.0F);
        }
        AL10.alSourcef(source, param, value);
    }
}
