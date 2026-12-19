package org.agmas.redpriest.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.agmas.redpriest.RedPriestClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 战争审判幻视（仅可怜者本地客户端）：其他所有玩家都摆出持刀攻击姿态。
 */
@Mixin(LivingEntity.class)
public class RedPriestHallucinationAttackMixin {

    @Inject(method = "getAttackAnim", at = @At("RETURN"), cancellable = true)
    private void redPriest$attack(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (!RedPriestClient.isHallucinating()) {
            return;
        }
        if (!((Object) this instanceof Player p) || p == Minecraft.getInstance().player) {
            return;
        }
        cir.setReturnValue(0.5f);
    }
}
