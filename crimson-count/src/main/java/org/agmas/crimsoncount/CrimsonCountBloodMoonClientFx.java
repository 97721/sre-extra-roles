package org.agmas.crimsoncount;

import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * 血月时刻的红色滤镜（类似亡命徒登场的血色滤镜）。
 *
 * <p>血月期间给所有玩家叠加一层暗红全屏滤镜，并在上下边缘加深形成血色暗角；
 * 世界雾色由 {@code CrimsonCountBloodMoonFogMixin} 同步染红。</p>
 */
public final class CrimsonCountBloodMoonClientFx {

    /** 滤镜颜色（暗红）。 */
    private static final int RED_RGB = 0xB00A0A;
    /** 滤镜最大不透明度（保留一定视野）。 */
    private static final float MAX_ALPHA = 0.42F;

    private CrimsonCountBloodMoonClientFx() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> renderOverlay(guiGraphics));
        // 一局结束后自动复位，避免滤镜残留到大厅/下一局。
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) {
                BloodMoonClientState.reset();
                return;
            }
            SREGameWorldComponent game = SREGameWorldComponent.KEY.get(client.level);
            if (!game.isRunning()) {
                BloodMoonClientState.reset();
            }
        });
    }

    private static void renderOverlay(GuiGraphics guiGraphics) {
        if (!BloodMoonClientState.isActive()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        int alpha = (int) (MAX_ALPHA * 255.0F);
        guiGraphics.fill(0, 0, width, height, (alpha << 24) | RED_RGB);
        // 上下边缘加深，形成血色压视野的暗角。
        int edgeAlpha = (int) (alpha * 0.8F);
        int barHeight = Math.max(14, Math.round(height * 0.14F));
        int edgeColor = (edgeAlpha << 24) | RED_RGB;
        guiGraphics.fill(0, 0, width, barHeight, edgeColor);
        guiGraphics.fill(0, height - barHeight, width, height, edgeColor);
    }
}
