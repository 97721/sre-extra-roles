package org.agmas.extraroles.client;

import io.wifi.starrailexpress.client.SREClient;
import io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen;
import io.wifi.starrailexpress.client.gui.screen.ingame.PlayerPaginationHelper;
import io.wifi.starrailexpress.client.gui.screen.ingame.RoleInventoryScreenExtension;
import io.wifi.starrailexpress.client.gui.screen.ingame.RoleScreenHelper;
import io.wifi.starrailexpress.util.SREPlayerUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.agmas.extraroles.ExtraRolesRoles;
import org.agmas.extraroles.packet.RouletteDevilC2SPacket;

/**
 * 低理智和成熟种子可挑战；尚在生长的种子也显示，但不能绕过服务端条件。
 */
public final class RouletteDevilRoleScreenExtension implements RoleInventoryScreenExtension {

    private static final String KEY = "hud.noellesroles.roulette_devil.";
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
    private LimitedInventoryScreen screen;
    private long lastRefresh = Long.MIN_VALUE;
    private List<PlayerInfo> displayedTargets = List.of();

    public RouletteDevilRoleScreenExtension() {
    }

    private RoleScreenHelper<PlayerInfo> helper(LimitedInventoryScreen screen) {
        if (helper == null) {
            helper = new RoleScreenHelper<>(
                    screen.player,
                    ExtraRolesRoles.ROULETTE_DEVIL,
                    (s, x, y, target, index) -> {
                        TargetHead widget = new TargetHead(s, x, y, target);
                        s.addRoleWidget(widget);
                        return widget;
                    },
                    TEXT_PROVIDER,
                    this::drawHint,
                    this::getTargets);
            helper.setNameExtractor(info -> info.getProfile().getName());
        }
        return helper;
    }

    @Override
    public void onInventoryScreenInit(LimitedInventoryScreen screen) {
        this.screen = screen;
        displayedTargets = getTargets();
        helper(screen).onInit(screen);
        helper(screen).attachSearchBox(screen);
    }

    @Override
    public void onInventoryScreenRender(LimitedInventoryScreen screen, GuiGraphics graphics,
            int mouseX, int mouseY, float delta) {
        long now = screen.player.level().getGameTime();
        if (now != lastRefresh) {
            lastRefresh = now;
            refreshTargets();
        }
        helper(screen).onRender(graphics, screen);
    }

    private List<PlayerInfo> getTargets() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null || client.getConnection() == null
                || SREClient.gameComponent == null) {
            return List.of();
        }
        return client.getConnection().getOnlinePlayers().stream().filter(info -> {
                    UUID id = info.getProfile().getId();
                    return !id.equals(client.player.getUUID())
                            && SREPlayerUtils.isPlayerAlive(client.level, id)
                            && (RouletteDevilClient.isLowSan(id) || RouletteDevilClient.isSeeded(id)
                                    || RouletteDevilClient.isMature(id));
                }).sorted(Comparator.comparing(info -> info.getProfile().getName(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private void refreshTargets() {
        if (screen == null) {
            return;
        }
        List<PlayerInfo> targets = getTargets();
        if (targets.equals(displayedTargets)) {
            return;
        }
        displayedTargets = targets;
        var pagination = helper(screen).getPaginationHelper();
        pagination.setPlayerEntries(targets);
        pagination.refreshPage(screen);
    }

    private void drawHint(GuiGraphics graphics, java.awt.Point center) {
        var client = Minecraft.getInstance();
        var font = client.font;
        var state = RouletteDevilClient.state();
        int line = font.lineHeight + 2;
        // 头像行在 center.y + 80、高 16；胜负目标放在列表下方，避免与快捷栏重叠。
        int goalY = center.y + 100;
        graphics.drawCenteredString(font, Component.translatable(KEY + "progress", state.wins(), state.required(),
                state.lives()), center.x, goalY, 0xFFD1B1ED);
        graphics.drawCenteredString(font, Component.translatable(KEY + "seeds", state.seeded().size(),
                state.mature().size()), center.x, goalY + line, 0xFFB2A5BD);
        Component selection = Component.translatable(KEY + (state.duelOpponent() != null ? "dueling" : "select"));
        graphics.drawCenteredString(font, selection, center.x, goalY + line * 2, 0xFFDDCCEE);
    }

    private static Component seedStatus(UUID target) {
        String stage = RouletteDevilClient.isMature(target) ? "mature"
                : RouletteDevilClient.isSeeded(target) ? "growing" : "none";
        return Component.translatable(KEY + "seed." + stage);
    }

    private static final class TargetHead extends Button {
        private final PlayerInfo target;

        private TargetHead(LimitedInventoryScreen screen, int x, int y, PlayerInfo target) {
            super(x, y, 16, 16, Component.literal(target.getProfile().getName()), button -> {
                UUID id = target.getProfile().getId();
                if (RouletteDevilClient.canChallenge(id)) {
                    // 只有挑战请求，绝不在本地种植、扣费、传送或开局。
                    ClientPlayNetworking.send(new RouletteDevilC2SPacket(1, id));
                    screen.onClose();
                }
            }, DEFAULT_NARRATION);
            this.target = target;
            active = RouletteDevilClient.canChallenge(target.getProfile().getId());
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            UUID id = target.getProfile().getId();
            active = RouletteDevilClient.canChallenge(id);
            super.renderWidget(graphics, mouseX, mouseY, delta);
            int color = RouletteDevilClient.isMature(id) ? 0xFFB477EE
                    : RouletteDevilClient.isLowSan(id) ? 0xFF3388FF : 0xFF766680;
            graphics.fill(getX() - 2, getY() - 2, getX() + 18, getY() + 18, 0xE0100A18);
            graphics.renderOutline(getX() - 2, getY() - 2, 20, 20, isHoveredOrFocused() ? 0xFFEEE0FF : color);
            PlayerFaceRenderer.draw(graphics, target.getSkin().texture(), getX(), getY(), 16);
            // 小点表示种子阶段：未种植不显示，成熟为亮紫，生长为灰紫。
            if (RouletteDevilClient.isSeeded(id) || RouletteDevilClient.isMature(id)) {
                graphics.fill(getX() + 12, getY() + 12, getX() + 17, getY() + 17,
                        RouletteDevilClient.isMature(id) ? 0xFFCC88FF : 0xFF766680);
            }
            if (!active) {
                graphics.fill(getX(), getY(), getX() + 16, getY() + 16, 0x88000000);
            }
            if (isHoveredOrFocused()) {
                var lines = new ArrayList<Component>();
                lines.add(getMessage());
                lines.add(seedStatus(id));
                lines.add(Component.translatable(KEY + (RouletteDevilClient.isLowSan(id) ? "low_san" : "not_low_san")));
                int cooldown = RouletteDevilClient.cooldownSeconds(id);
                if (cooldown > 0) {
                    lines.add(Component.translatable(KEY + "cooldown", cooldown));
                }
                lines.add(Component.translatable(KEY + (active ? "challenge" : "unavailable")));
                graphics.renderComponentTooltip(Minecraft.getInstance().font, lines, mouseX, mouseY);
            }
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
            // 头像替代文字；玩家名仍用于悬浮提示、搜索和无障碍旁白。
        }
    }
}
