package org.agmas.extraroles.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * 轮盘赌界面用到的轻量绘制表面。
 *
 * <p>Ricord 原版有一套更大的 MidnightUiKit；这里只保留轮盘赌界面实际调用的
 * 四个方法，使用原版 {@code GuiGraphics} 的渐变与描边实现同样的视觉层次，
 * 避免把整套 UI 工具库搬进扩展模组。</p>
 */
public final class UiSurface {

    public static final int RADIUS_CARD = 4;
    public static final int RADIUS_ROW = 3;
    public static final int RADIUS_CHIP = 2;
    public static final int SCROLL_WIDTH = 6;

    private UiSurface() {
    }

    public static void obsidianPanel(GuiGraphics g, int x, int y, int w, int h, float alpha) {
        obsidianPanel(g, x, y, w, h, SRETheme.GOLD, alpha);
    }

    public static void obsidianPanel(GuiGraphics g, int x, int y, int w, int h, int accentColor, float alpha) {
        if (w <= 0 || h <= 0 || alpha <= 0.01F) {
            return;
        }
        int x2 = x + w;
        int y2 = y + h;
        int topFill = SRETheme.scaleAlpha(SRETheme.SURFACE_TOP, alpha);
        int botFill = SRETheme.scaleAlpha(SRETheme.SURFACE_BOTTOM, alpha);
        g.fillGradient(x + 1, y + 1, x2 - 1, y2 - 1, topFill, botFill);

        int glowH = Math.min(26, h / 3);
        if (glowH > 2) {
            g.fillGradient(x + 2, y + 1, x2 - 2, y + 1 + glowH,
                    SRETheme.withAlpha(accentColor, 0.10F * alpha),
                    SRETheme.withAlpha(accentColor, 0.0F));
        }

        g.renderOutline(x, y, w, h, SRETheme.withAlpha(SRETheme.BORDER, 0.85F * alpha));
        if (w > 16) {
            g.fill(x + 6, y + 1, x2 - 6, y + 2, SRETheme.withAlpha(SRETheme.GILT, 0.34F * alpha));
            g.fill(x + 10, y2 - 2, x2 - 10, y2 - 1, SRETheme.withAlpha(accentColor, 0.22F * alpha));
        }
    }

    public static void controlCard(GuiGraphics g, int x, int y, int w, int h,
            float hover, boolean selected, boolean active, int accentColor, float alpha) {
        if (w <= 0 || h <= 0 || alpha <= 0.01F) {
            return;
        }
        float hv = active ? Mth.clamp(hover, 0.0F, 1.0F) : 0.0F;
        int accent = accentColor == 0 ? SRETheme.GOLD : accentColor;
        int x2 = x + w;
        int y2 = y + h;

        int topBg;
        int botBg;
        if (!active) {
            topBg = SRETheme.withAlpha(0xFF151319, 0.72F * alpha);
            botBg = SRETheme.withAlpha(0xFF0E0C12, 0.78F * alpha);
        } else if (selected) {
            topBg = SRETheme.scaleAlpha(SRETheme.blendColors(SRETheme.SELECTED_TOP, accent, 0.16F), alpha);
            botBg = SRETheme.scaleAlpha(SRETheme.SELECTED_BOTTOM, alpha);
        } else {
            topBg = SRETheme.scaleAlpha(SRETheme.blendColors(SRETheme.CARD_BG_TOP, SRETheme.CARD_BG_HOVER, hv), alpha);
            botBg = SRETheme.scaleAlpha(SRETheme.blendColors(SRETheme.CARD_BG_BOTTOM, SRETheme.CARD_BG_HOVER_BOTTOM, hv), alpha);
        }
        g.fillGradient(x + 1, y + 1, x2 - 1, y2 - 1, topBg, botBg);

        float glow = selected ? Math.max(0.55F, hv) : hv;
        if (glow > 0.03F && active) {
            g.fillGradient(x + 1, y + 1, x2 - 1, y + Math.max(4, h / 2),
                    SRETheme.withAlpha(accent, 0.18F * glow * alpha),
                    SRETheme.withAlpha(accent, 0.0F));
        }

        int border = !active ? SRETheme.withAlpha(SRETheme.CARD_BORDER, 0.70F * alpha)
                : (selected ? SRETheme.withAlpha(SRETheme.GILT, 0.92F * alpha)
                : SRETheme.withAlpha(SRETheme.blendColors(SRETheme.BORDER, accent, hv * 0.85F), 0.90F * alpha));
        g.renderOutline(x, y, w, h, border);

        if (active && w > 12) {
            g.fill(x + 2, y + 1, x2 - 2, y + 2,
                    SRETheme.withAlpha(SRETheme.GILT, (0.14F + 0.34F * glow) * alpha));
        }
        if (active && (glow > 0.04F || selected) && w > 10) {
            float barRatio = selected ? 1.0F : (0.28F + 0.72F * glow);
            int halfSpan = Math.max(2, Math.round((w - 6) * 0.5F * barRatio));
            int cx = x + w / 2;
            g.fill(cx - halfSpan, y2 - 2, cx + halfSpan, y2 - 1,
                    SRETheme.withAlpha(selected ? SRETheme.GILT : accent, (0.45F + 0.55F * glow) * alpha));
        }
        if (selected && h > 8) {
            g.fill(x + 1, y + 3, x + 3, y2 - 3, SRETheme.withAlpha(SRETheme.GILT, 0.95F * alpha));
        }
    }

    public static void midnightBackdrop(GuiGraphics g, int width, int height, int accentColor) {
        if (height <= 0 || width <= 0) {
            return;
        }
        int accent = accentColor == 0 ? SRETheme.GOLD : accentColor;
        g.fillGradient(0, 0, width, height, SRETheme.SCREEN_TOP, SRETheme.SCREEN_BOTTOM);
        int glowH = Math.max(48, height / 3);
        g.fillGradient(0, 0, width, glowH,
                SRETheme.withAlpha(accent, 0.10F), SRETheme.withAlpha(accent, 0.0F));
        g.fill(0, 0, width, 1, SRETheme.withAlpha(accent, 0.55F));
        g.fill(0, height - 1, width, height, SRETheme.withAlpha(SRETheme.BORDER, 0.52F));
    }

    public static void scrollbar(GuiGraphics g, int x, int y, int height, int thumbY, int thumbH, boolean hover) {
        if (height <= 0 || thumbH <= 0) {
            return;
        }
        g.fill(x, y, x + SCROLL_WIDTH, y + height, SRETheme.SCROLL_TRACK);
        g.fill(x, thumbY, x + SCROLL_WIDTH, thumbY + thumbH,
                hover ? SRETheme.SCROLL_THUMB_HOVER : SRETheme.SCROLL_THUMB);
        if (thumbH > 6) {
            g.fill(x + 1, thumbY + 1, x + SCROLL_WIDTH - 1, thumbY + 2,
                    hover ? SRETheme.SCROLL_THUMB_HOVER_LIGHT : SRETheme.SCROLL_THUMB_LIGHT);
        }
    }
}
