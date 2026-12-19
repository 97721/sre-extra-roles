package org.agmas.redpriest.mixin;

import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.network.original.KnifeStabPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.agmas.redpriest.RedPriestRoleData;
import org.agmas.redpriest.RedPriestSoundContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在红祭司处理刀命中包期间打上标记，使 RedPriestSilentKnifeMixin 能静音被击中者身上的刀命中音效。
 */
@Mixin(targets = "io.wifi.starrailexpress.network.original.KnifeStabPayload$Receiver")
public class RedPriestKnifeStabMixin {

    private static final String RECEIVE = "receive(Lio/wifi/starrailexpress/network/original/KnifeStabPayload;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    @Inject(method = RECEIVE, at = @At("HEAD"))
    private void redPriest$enter(KnifeStabPayload payload, ServerPlayNetworking.Context context, CallbackInfo ci) {
        if (context.player() != null
                && RoleData.getNullable(RedPriestRoleData.class, context.player()) != null) {
            RedPriestSoundContext.enter();
        }
    }

    @Inject(method = RECEIVE, at = @At("RETURN"))
    private void redPriest$exit(KnifeStabPayload payload, ServerPlayNetworking.Context context, CallbackInfo ci) {
        if (context.player() != null
                && RoleData.getNullable(RedPriestRoleData.class, context.player()) != null) {
            RedPriestSoundContext.exit();
        }
    }
}
