package org.agmas.crimsoncount;

import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 大蒜：吸血鬼猎人右键使用，令附近 5 格的深红伯爵失明 4 秒。
 */
public class GarlicItem extends Item {

    /** 生效范围（格）。 */
    public static final double RANGE = 5.0;
    /** 失明时长（4 秒）。 */
    public static final int BLIND_TICKS = 80;

    public GarlicItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(sp.level());
        boolean hit = false;
        for (ServerPlayer p : sp.serverLevel().players()) {
            if (p == sp || !GameUtils.isPlayerAliveAndSurvival(p) || !game.isRole(p, CrimsonCount.CRIMSON_COUNT)) {
                continue;
            }
            if (p.distanceToSqr(sp) <= RANGE * RANGE) {
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS, 0, false, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, BLIND_TICKS, 0, false, false, true));
                hit = true;
            }
        }
        if (hit) {
            sp.displayClientMessage(Component.translatable("message.noellesroles.garlic.blinded")
                    .withStyle(ChatFormatting.GOLD), true);
            if (!sp.isCreative()) {
                stack.shrink(1);
            }
            return InteractionResultHolder.consume(stack);
        }
        sp.displayClientMessage(Component.translatable("message.noellesroles.garlic.no_target")
                .withStyle(ChatFormatting.GRAY), true);
        return InteractionResultHolder.fail(stack);
    }
}
