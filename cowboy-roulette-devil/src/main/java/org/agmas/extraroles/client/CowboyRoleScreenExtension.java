package org.agmas.extraroles.client;

import io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen;
import io.wifi.starrailexpress.client.gui.screen.ingame.PlayerPaginationHelper;
import io.wifi.starrailexpress.client.gui.screen.ingame.RoleInventoryScreenExtension;
import io.wifi.starrailexpress.client.gui.screen.ingame.RoleScreenHelper;
import java.awt.Color;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import org.agmas.extraroles.ExtraRolesRoles;
import org.agmas.extraroles.cowboy.CowboyDuelManager;

/**
 * 西部牛仔的背包选人扩展。
 *
 * <p>通过本体的 {@code setInventoryScreenExtensionFactory} 注册，不再需要
 * 修改 {@code LimitedInventoryScreen} 的 Mixin。</p>
 */
public final class CowboyRoleScreenExtension implements RoleInventoryScreenExtension {

    private static final PlayerPaginationHelper.PaginationTextProvider TEXT_PROVIDER =
            new PlayerPaginationHelper.PaginationTextProvider() {
                @Override
                public String getPageTranslationKey() {
                    return "hud.pagination.page";
                }

                @Override
                public String getPrevTranslationKey() {
                    return "hud.pagination.prev";
                }

                @Override
                public String getNextTranslationKey() {
                    return "hud.pagination.next";
                }
            };

    private RoleScreenHelper<PlayerInfo> helper;

    public CowboyRoleScreenExtension() {
    }

    private RoleScreenHelper<PlayerInfo> helper(LimitedInventoryScreen screen) {
        if (helper == null) {
            helper = new RoleScreenHelper<>(
                    screen.player,
                    ExtraRolesRoles.COWBOY,
                    (s, x, y, target, index) -> {
                        CowboyDuelWidget widget = new CowboyDuelWidget(s, x, y, target);
                        s.addRoleWidget(widget);
                        return widget;
                    },
                    TEXT_PROVIDER,
                    this::drawHint,
                    this::getEligibleTargets);
        }
        return helper;
    }

    @Override
    public void onInventoryScreenInit(LimitedInventoryScreen screen) {
        helper(screen).onInit(screen);
    }

    @Override
    public void onInventoryScreenRender(LimitedInventoryScreen screen, GuiGraphics graphics,
            int mouseX, int mouseY, float delta) {
        helper(screen).onRender(graphics, screen);
    }

    private void drawHint(GuiGraphics context, java.awt.Point point) {
        Minecraft client = Minecraft.getInstance();
        if (client.font == null || client.player == null) {
            return;
        }
        Component text = Component.translatable("hud.noellesroles.cowboy.duel_selection",
                CowboyDuelManager.COST, (int) CowboyDuelManager.RANGE);
        int textWidth = client.font.width(text);
        context.drawString(client.font, text,
                point.x - textWidth / 2, point.y + 40, Color.ORANGE.getRGB());
    }

    /** 决斗候选目标为范围内的其他存活玩家。 */
    private List<PlayerInfo> getEligibleTargets() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null || client.getConnection() == null) {
            return List.of();
        }
        final double rangeSqr = CowboyDuelManager.RANGE * CowboyDuelManager.RANGE;
        return client.getConnection().getListedOnlinePlayers().stream()
                .filter(info -> !info.getProfile().getId().equals(client.player.getUUID()))
                .filter(info -> info.getGameMode() == GameType.ADVENTURE)
                .filter(info -> {
                    var target = client.level.getPlayerByUUID(info.getProfile().getId());
                    return target != null && target.distanceToSqr(client.player) <= rangeSqr
                            && CowboyDuelManager.canChallenge(target);
                })
                .collect(Collectors.toList());
    }
}
