package org.agmas.extraroles.client;

import io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import org.agmas.extraroles.cowboy.CowboyDuelManager;
import org.agmas.extraroles.cowboy.CowboyRoleData;
import org.agmas.extraroles.packet.CowboyDuelC2SPacket;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;

/**
 * 西部牛仔·决斗目标选择组件。
 *
 * <p>显示可拉取决斗的存活玩家头像；点击即请求对其发起决斗（花费
 * {@link CowboyDuelManager#COST} 金币、60 秒冷却）。
 * 真正的校验（角色 / 金币 / 冷却 / 领域互斥）都在服务端接收端完成。
 */
public class CowboyDuelWidget extends Button {
    public final LimitedInventoryScreen screen;
    public final PlayerInfo targetPlayer;

    public CowboyDuelWidget(LimitedInventoryScreen screen, int x, int y,
            @NotNull PlayerInfo targetPlayer) {
        super(x, y, 16, 16, Component.literal(targetPlayer.getProfile().getName()), (button) -> {
            AbstractClientPlayer player = Minecraft.getInstance().player;
            if (player != null && isReady(player)) {
                ClientPlayNetworking.send(new CowboyDuelC2SPacket(targetPlayer.getProfile().getId()));
            }
        }, DEFAULT_NARRATION);
        this.screen = screen;
        this.targetPlayer = targetPlayer;
    }

    private static boolean isReady(AbstractClientPlayer player) {
        CowboyRoleData comp = CowboyRoleData.get(player);
        return comp != null && comp.isDuelReady();
    }

    @Override
    protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        AbstractClientPlayer player = Minecraft.getInstance().player;
        if (player == null)
            return;
        CowboyRoleData comp = CowboyRoleData.get(player);
        if (comp == null)
            return;
        boolean ready = comp.isDuelReady();

        super.renderWidget(context, mouseX, mouseY, delta);
        if (!ready) {
            context.setColor(0.25f, 0.25f, 0.25f, 0.5f);
        }
        // 不直接引用 Wathe 的 ShopEntry.Type 纹理，避免扩展模组编译依赖 Wathe 的映射版本。
        context.fill(this.getX() - 2, this.getY() - 2, this.getX() + 18, this.getY() + 18, 0x80101010);
        PlayerFaceRenderer.draw(context, targetPlayer.getSkin().texture(), this.getX(), this.getY(), 16);

        if (this.isHovered()) {
            drawSlotHighlight(context, this.getX(), this.getY());
            context.renderTooltip(Minecraft.getInstance().font,
                    Component.nullToEmpty(targetPlayer.getProfile().getName()),
                    this.getX() - 4 - Minecraft.getInstance().font.width(targetPlayer.getProfile().getName()) / 2,
                    this.getY() - 9);
        }
        context.setColor(1f, 1f, 1f, 1f);

        if (!ready) {
            int cooldownSeconds = (comp.duelCooldownTicks + 19) / 20;
            context.drawString(Minecraft.getInstance().font, cooldownSeconds + "s",
                    this.getX(), this.getY(), Color.RED.getRGB(), true);
        }
    }

    private void drawSlotHighlight(GuiGraphics context, int x, int y) {
        int color = -1862287543;
        context.fillGradient(RenderType.guiOverlay(), x, y, x + 16, y + 14, color, color, 0);
        context.fillGradient(RenderType.guiOverlay(), x, y + 14, x + 15, y + 15, color, color, 0);
        context.fillGradient(RenderType.guiOverlay(), x, y + 15, x + 14, y + 16, color, color, 0);
    }

    @Override
    public void renderString(GuiGraphics context, Font textRenderer, int color) {
        // 空实现：只画头像与冷却角标
    }
}
