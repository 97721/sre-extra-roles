package org.agmas.extraroles.mixin;

import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import org.agmas.extraroles.roulette.RouletteDevilRole;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 所有视线目标射线（枪械、刀具、技能瞄准、HUD 目标提示）都跳过轮盘恶魔。
 *
 * <p>Ricord 原版是在十余把枪各自的 getGunTarget 里调用
 * {@code RouletteDevilRole.canTarget(entity)}；这里在共享入口统一包装
 * 谓词，等价于“子弹穿过身体 / 技能无法选中”。</p>
 */
@Mixin(ProjectileUtil.class)
public abstract class ProjectileTargetMixin {
    @ModifyVariable(method = "getHitResultOnViewVector", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static Predicate<Entity> extra$skipRouletteDevil(Predicate<Entity> predicate) {
        return entity -> RouletteDevilRole.canTarget(entity) && predicate.test(entity);
    }
}
