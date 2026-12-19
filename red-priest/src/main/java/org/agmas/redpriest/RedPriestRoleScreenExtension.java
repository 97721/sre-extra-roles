package org.agmas.redpriest;

import io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen;
import io.wifi.starrailexpress.client.gui.screen.ingame.RoleScreenHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import org.agmas.noellesroles.client.rolescreen.PlayerListRoleScreenExtension;

import java.awt.Point;
import java.util.List;
import java.util.stream.Collectors;

/** 绾㈢キ鍙歌儗鍖呯晫闈㈡墿灞曪細鍦ㄥ晢搴椾笅鏂规樉绀虹帺瀹跺ご鍍忓垪琛紙绫讳技鎿嶇旱甯堬級銆?*/
public final class RedPriestRoleScreenExtension extends PlayerListRoleScreenExtension<PlayerInfo> {

    public RedPriestRoleScreenExtension() {
    }

    @Override
    protected RoleScreenHelper<PlayerInfo> createHelper(LocalPlayer player) {
        RoleScreenHelper<PlayerInfo> helper = new RoleScreenHelper<>(
                player,
                RedPriestAddon.RED_PRIEST,
                this::createWidget,
                TEXT_PROVIDER,
                this::drawHint,
                this::getEligiblePlayers);
        helper.setNameExtractor(info -> info.getProfile().getName());
        return helper;
    }

    private RedPriestPlayerWidget createWidget(LimitedInventoryScreen screen, int x, int y, PlayerInfo info, int index) {
        RedPriestPlayerWidget widget = new RedPriestPlayerWidget(screen, x, y, info);
        screen.addRoleWidget(widget);
        return widget;
    }

    private void drawHint(GuiGraphics context, Point point) {
        Minecraft client = Minecraft.getInstance();
        Component text = Component.translatable("hud.noellesroles.red_priest.select");
        context.drawString(client.font, text, point.x - client.font.width(text) / 2, point.y + 40, 0xFFAA0000);
    }

    private List<PlayerInfo> getEligiblePlayers() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null || client.getConnection() == null) {
            return List.of();
        }
        return client.getConnection().getOnlinePlayers().stream()
                .filter(info -> isEligible(client, info))
                .collect(Collectors.toList());
    }

    private boolean isEligible(Minecraft client, PlayerInfo info) {
        return !info.getProfile().getId().equals(client.player.getUUID())
                && info.getGameMode() == GameType.ADVENTURE;
    }
}
