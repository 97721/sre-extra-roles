package org.agmas.redpriest.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.agmas.redpriest.RedPriestClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 战争审判幻视（仅可怜者本地客户端）：把其他玩家的手臂强行摆成举刀准备攻击的姿势。
 * 放在 PlayerModel.setupAnim 末尾，避免被其他动画模组（如 Not Enough Animations）覆盖回自然姿势。
 */
@Mixin(value = PlayerModel.class, priority = 800)
public class RedPriestHallucinationPoseMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void redPriest$attackPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !(entity instanceof Player) || entity == client.player) {
            return;
        }
        if (!RedPriestClient.isHallucinating()) {
            return;
        }
        PlayerModel<?> self = (PlayerModel<?>) (Object) this;
        // 右臂高举持刀，左臂略微抬起，形成准备攻击的姿态
        self.rightArm.xRot = -1.35F;
        self.rightArm.yRot = 0.15F;
        self.rightArm.zRot = 0.0F;
        self.leftArm.xRot = -0.5F;
        self.leftArm.yRot = -0.15F;
        self.leftArm.zRot = 0.0F;
    }
}
