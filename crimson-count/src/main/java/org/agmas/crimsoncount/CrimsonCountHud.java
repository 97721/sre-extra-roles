package org.agmas.crimsoncount;

import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.cca.SREArmorPlayerComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.agmas.noellesroles.client.event.RoleHudRenderCallback;

/**
 * 深红伯爵 HUD：右下角显示当前形态、吸食进度条，以及吸食 / 变身冷却。
 */
public final class CrimsonCountHud {

    private CrimsonCountHud() {
    }

    public static void register() {
        RoleHudRenderCallback.EVENT.register(CrimsonCount.CRIMSON_COUNT_ID, (context, tickCounter) -> {
            var player = Minecraft.getInstance().player;
            if (player == null) {
                return;
            }
            var opt = RoleData.getOptional(CrimsonCountRoleData.class, player);
            if (opt.isEmpty()) {
                return;
            }
            CrimsonCountRoleData data = opt.get();
            var font = Minecraft.getInstance().font;
            int x = context.guiWidth() - 10;
            int y = context.guiHeight() - 44;

            Component form = Component.translatable(
                    "hud.noellesroles.crimson_count.form." + data.getSelectedForm().name().toLowerCase());
            context.drawString(font, form, x - font.width(form), y, 0xFFAA2222);

            // 护盾 UI（血月 1 层 / 最终决战 3 层）
            int lineY = y - 12;
            int armor = SREArmorPlayerComponent.KEY.get(player).getArmor();
            if (armor > 0) {
                Component shield = Component.translatable("hud.noellesroles.crimson_count.shield", armor);
                context.drawString(font, shield, x - font.width(shield), lineY, 0xFF66CCFF);
                lineY -= 12;
            }

            // 冷却
            if (data.absorbCooldownRemaining > 0) {
                Component cd = Component.translatable("hud.noellesroles.crimson_count.absorb_cd",
                        (int) Math.ceil(data.absorbCooldownRemaining / 20.0));
                context.drawString(font, cd, x - font.width(cd), lineY, 0xFFFF8888);
                lineY -= 12;
            }
            if (data.transformCooldownRemaining > 0) {
                Component cd = Component.translatable("hud.noellesroles.crimson_count.transform_cd",
                        (int) Math.ceil(data.transformCooldownRemaining / 20.0));
                context.drawString(font, cd, x - font.width(cd), lineY, 0xFFFF8888);
                lineY -= 12;
            }
            if (data.formAbilityCooldownRemaining > 0) {
                Component cd = Component.translatable("hud.noellesroles.crimson_count.ability_cd",
                        (int) Math.ceil(data.formAbilityCooldownRemaining / 20.0));
                context.drawString(font, cd, x - font.width(cd), lineY, 0xFFFF8888);
            }

            int barW = 90;
            int barH = 6;
            int bx = x - barW;
            int by = y + 12;
            context.fill(bx - 1, by - 1, bx + barW + 1, by + barH + 1, 0xAA000000);
            context.fill(bx, by, bx + barW, by + barH, 0x66000000);
            float pct = data.bloodMoonThreshold <= 0 ? 0f
                    : Math.min(1f, (float) data.absorbCount / (float) data.bloodMoonThreshold);
            int fill = Math.round(barW * pct);
            if (fill > 0) {
                context.fill(bx, by, bx + fill, by + barH, 0xFFAA1111);
            }
            Component count = Component.literal(data.absorbCount + " / " + data.bloodMoonThreshold);
            context.drawString(font, count, bx, by + barH + 4, 0xFFFFAAAA);

            // 左下角：缺血计时（60 秒不吸食就会死）
            if (data.bloodLossRemaining > 0) {
                Component bl = Component.translatable("hud.noellesroles.crimson_count.blood_loss",
                        (int) Math.ceil(data.bloodLossRemaining / 20.0));
                context.drawString(font, bl, 10, context.guiHeight() - 20, 0xFFFF3333);
            }
        });
    }
}
