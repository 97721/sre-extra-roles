package org.agmas.crimsoncount.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.agmas.crimsoncount.CrimsonCountClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 蜘蛛形态爬墙：在客户端 travel 入口把输入位移改成「沿视线攀爬的速度」，并关掉重力。
 *
 * <p>与本体 4.5.0 的童子军爬墙同理：玩家位移是客户端权威的，所以必须在客户端 travel 里接管。</p>
 */
@Mixin(LivingEntity.class)
public class SpiderClimbMixin {

    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3 crimson$spiderClimb(Vec3 input) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof Player player) || player.level() == null || !player.level().isClientSide()) {
            return input;
        }
        // 蝙蝠：禁跳图里用视线方向飞行（跳跃键被锁也能飞）
        if (CrimsonCountClient.isBatControlledFlight(player)) {
            player.setNoGravity(true);
            player.resetFallDistance();
            player.setDeltaMovement(CrimsonCountClient.flightVelocity(player, input));
            return Vec3.ZERO;
        }
        if (!CrimsonCountClient.isSpiderClimbing(player)) {
            return input;
        }
        player.setNoGravity(true);
        player.setSprinting(false);
        player.resetFallDistance();
        CrimsonCountClient.CLIMBING = true;
        player.setDeltaMovement(CrimsonCountClient.climbVelocity(player, input));
        return Vec3.ZERO;
    }
}
