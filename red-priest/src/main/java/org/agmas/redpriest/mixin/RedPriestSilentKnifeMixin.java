package org.agmas.redpriest.mixin;

import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.index.TMMSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import org.agmas.redpriest.RedPriestRoleData;
import org.agmas.redpriest.RedPriestSoundContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 红祭司被动：出刀无声。
 * <p>
 * 注意 Player 重写了 {@code Entity#playSound(SoundEvent,float,float)}，
 * 所以必须挂在 Player 上而不是 Entity 上，否则按键/命中音效会绕过本 Mixin。
 * <ul>
 * <li>右键准备持刀（ITEM_KNIFE_PREPARE）：红祭司本人（客户端 + 服务端）不发声；</li>
 * <li>命中（ITEM_KNIFE_STAB）：命中音效是在被击中者身上播放的，因此由
 * {@code KnifeStabPayload} 的接收器标记「本次由红祭司造成」，这里一并静音。</li>
 * </ul>
 */
@Mixin(Player.class)
public class RedPriestSilentKnifeMixin {

    @Inject(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", at = @At("HEAD"), cancellable = true)
    private void redPriest$silentKnife(SoundEvent sound, float volume, float pitch, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (sound == TMMSounds.ITEM_KNIFE_PREPARE) {
            if (RoleData.getNullable(RedPriestRoleData.class, self) != null) {
                ci.cancel();
            }
            return;
        }
        if (sound == TMMSounds.ITEM_KNIFE_STAB) {
            if (RedPriestSoundContext.isActive()
                    || RoleData.getNullable(RedPriestRoleData.class, self) != null) {
                ci.cancel();
            }
        }
    }
}
