package org.agmas.redpriest;

import io.wifi.starrailexpress.api.data.RoleData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.agmas.noellesroles.client.event.RoleHudRenderCallback;

/**
 * 红祭司 HUD：右下角显示当前技能、可怜者数量与各项冷却。
 */
public final class RedPriestHud {

    private RedPriestHud() {
    }

    public static void register() {
        RoleHudRenderCallback.EVENT.register(RedPriestAddon.RED_PRIEST_ID, (context, tickCounter) -> {
            var player = Minecraft.getInstance().player;
            if (player == null) {
                return;
            }
            var opt = RoleData.getOptional(RedPriestRoleData.class, player);
            if (opt.isEmpty()) {
                return;
            }
            RedPriestRoleData data = opt.get();
            var font = Minecraft.getInstance().font;
            int x = context.guiWidth() - 10;
            int y = context.guiHeight() - 44;

            // 当前技能
            Component skill = Component.translatable("hud.noellesroles.red_priest.skill",
                    Component.translatable(data.isSecondSkill()
                            ? "hud.noellesroles.red_priest.ultimate"
                            : "hud.noellesroles.red_priest.judgment"));
            context.drawString(font, skill, x - font.width(skill), y, 0xFFAA2222);
            int lineY = y - 12;

            // 可怜者数量
            Component marked = Component.translatable("hud.noellesroles.red_priest.marked", data.getPitifulCount());
            context.drawString(font, marked, x - font.width(marked), lineY, 0xFF66CCFF);
            lineY -= 12;

            // 终极战争已使用
            if (data.isSecondSkill() && data.isUltimateUsed()) {
                Component used = Component.translatable("hud.noellesroles.red_priest.ultimate_used");
                context.drawString(font, used, x - font.width(used), lineY, 0xFF888888);
                lineY -= 12;
            }

            // 战争审判进行中
            if (data.judgmentRemaining > 0) {
                Component active = Component.translatable("hud.noellesroles.red_priest.judgment_active",
                        (int) Math.ceil(data.judgmentRemaining / 20.0));
                context.drawString(font, active, x - font.width(active), lineY, 0xFFFFCC66);
                lineY -= 12;
            }

            // 战争审判冷却
            if (data.judgmentCooldownRemaining > 0) {
                Component cd = Component.translatable("hud.noellesroles.red_priest.judgment_cd",
                        (int) Math.ceil(data.judgmentCooldownRemaining / 20.0));
                context.drawString(font, cd, x - font.width(cd), lineY, 0xFFFF8888);
                lineY -= 12;
            }

            // 标记冷却
            if (data.markCooldownRemaining > 0) {
                Component cd = Component.translatable("hud.noellesroles.red_priest.mark_cd",
                        (int) Math.ceil(data.markCooldownRemaining / 20.0));
                context.drawString(font, cd, x - font.width(cd), lineY, 0xFFFF8888);
                lineY -= 12;
            }

            // 按键提示
            Component hint = Component.translatable("hud.noellesroles.red_priest.hint");
            context.drawString(font, hint, x - font.width(hint), y + 12, 0xFFAAAAAA);
        });
    }
}
