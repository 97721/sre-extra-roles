package org.agmas.redpriest.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.agmas.redpriest.RedPriestClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 战争审判幻视（仅可怜者本地客户端）：所有其他玩家都面向自己。
 */
@Mixin(LivingEntityRenderer.class)
public class RedPriestHallucinationRotationMixin {

    @ModifyVariable(method = "setupRotations", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float redPriest$faceMe(float rotationYaw, LivingEntity entity, PoseStack poseStack, float ageInTicks,
            float rotYaw, float partialTicks, float scale) {
        Minecraft client = Minecraft.getInstance();
        Player local = client.player;
        if (local == null || entity == local || !(entity instanceof Player)) {
            return rotationYaw;
        }
        if (!RedPriestClient.isHallucinating()) {
            return rotationYaw;
        }
        double dx = local.getX() - entity.getX();
        double dz = local.getZ() - entity.getZ();
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
    }
}
