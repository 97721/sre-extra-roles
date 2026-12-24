package org.agmas.extraroles.mixin.client;

import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.agmas.noellesroles.client.ClientAbilityHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 客户端技能瞄准同样跳过轮盘恶魔，避免显示不可用的准星目标。 */
@Mixin(ClientAbilityHandler.class)
public abstract class ClientAbilityDevilMixin {
    @Inject(method = "findTarget", at = @At("RETURN"), cancellable = true)
    private static void extra$skipDevilTarget(Minecraft client, Predicate<Entity> targetType,
            CallbackInfoReturnable<UUID> cir) {
        UUID id = cir.getReturnValue();
        if (id == null || client.level == null) {
            return;
        }
        Player target = client.level.getPlayerByUUID(id);
        if (target != null && !RouletteDevilRole.canTarget(target)) {
            cir.setReturnValue(null);
        }
    }
}
