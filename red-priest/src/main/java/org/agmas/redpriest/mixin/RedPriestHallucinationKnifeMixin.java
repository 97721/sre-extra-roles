package org.agmas.redpriest.mixin;

import io.wifi.starrailexpress.index.TMMItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.agmas.redpriest.RedPriestClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 战争审判幻视（仅可怜者本地客户端）：
 * 让其他所有玩家的主手/副手都返回一把刀，这样无论他们原本手里有没有东西都会 "持刀"。
 * （改在 getMainHandItem/getOffhandItem 上，避免 ItemInHandLayer 因为空手而跳过手持物品渲染）
 *
 * 注意：这里不能在静态字段里 new ItemStack(TMMItems.KNIFE)，
 * 因为 mixin 的静态字段会并入 LivingEntity 的 <clinit>，在物品注册前就被求值导致启动崩溃。
 */
@Mixin(LivingEntity.class)
public class RedPriestHallucinationKnifeMixin {

    private static ItemStack hallucinationKnife;

    private static ItemStack getHallucinationKnife() {
        if (hallucinationKnife == null) {
            hallucinationKnife = new ItemStack(TMMItems.KNIFE);
        }
        return hallucinationKnife;
    }

    private static boolean shouldShowKnife(LivingEntity entity) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !(entity instanceof Player) || entity == client.player) {
            return false;
        }
        return RedPriestClient.isHallucinating();
    }

    @Inject(method = "getMainHandItem", at = @At("HEAD"), cancellable = true)
    private void redPriest$knifeMain(CallbackInfoReturnable<ItemStack> cir) {
        if (shouldShowKnife((LivingEntity) (Object) this)) {
            cir.setReturnValue(getHallucinationKnife());
        }
    }

    @Inject(method = "getOffhandItem", at = @At("HEAD"), cancellable = true)
    private void redPriest$knifeOff(CallbackInfoReturnable<ItemStack> cir) {
        if (shouldShowKnife((LivingEntity) (Object) this)) {
            cir.setReturnValue(getHallucinationKnife());
        }
    }
}
