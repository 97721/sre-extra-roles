package org.agmas.redpriest;

import io.wifi.starrailexpress.api.data.RoleData;
import io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/**
 * 红祭司头像部件：点击发送选择包（服务端按技能决定标记可怜者或终极击杀）。
 * 已被标记成可怜者的玩家头像显示为黑色。
 */
public class RedPriestPlayerWidget extends Button {

    private final PlayerInfo target;

    public RedPriestPlayerWidget(LimitedInventoryScreen screen, int x, int y, PlayerInfo target) {
        super(x, y, 16, 16, Component.literal(target.getProfile().getName()), button ->
                ClientPlayNetworking.send(new RedPriestSelectC2SPacket(target.getProfile().getId())),
                DEFAULT_NARRATION);
        this.target = target;
    }

    @Override
    protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.renderWidget(context, mouseX, mouseY, delta);
        PlayerFaceRenderer.draw(context, target.getSkin().texture(), getX(), getY(), 16);
        var client = Minecraft.getInstance();
        if (client.player != null) {
            var opt = RoleData.getOptional(RedPriestRoleData.class, client.player);
            if (opt.isPresent() && opt.get().isPitiful(target.getProfile().getId())) {
                // 已选为可怜者：头像变黑
                context.fill(getX(), getY(), getX() + 16, getY() + 16, 0xFF000000);
            }
        }
    }
}
