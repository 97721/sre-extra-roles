package org.agmas.extraroles;

import java.util.UUID;

/**
 * 语音插件桥接。
 *
 * <p>本体 4.5.0 的 {@code TrainVoicePlugin} 实现了语音聊天 API 的接口；
 * 扩展模组没有把 voicechat API 作为编译依赖，因此用反射调用，
 * 在未安装语音聊天或接口变更时静默跳过。</p>
 */
public final class ExtraRolesVoice {

    private ExtraRolesVoice() {
    }

    public static void resetPlayer(UUID player) {
        if (player == null) {
            return;
        }
        try {
            Class<?> type = Class.forName("io.wifi.starrailexpress.compat.TrainVoicePlugin");
            type.getMethod("resetPlayer", UUID.class).invoke(null, player);
        } catch (Throwable ignored) {
            // 语音聊天不是硬依赖。
        }
    }
}
