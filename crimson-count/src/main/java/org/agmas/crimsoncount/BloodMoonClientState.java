package org.agmas.crimsoncount;

/**
 * 客户端血月状态：由 {@code BloodMoonStateS2CPacket} 同步，供红色滤镜与红色雾共用。
 */
public final class BloodMoonClientState {

    private static boolean active = false;

    private BloodMoonClientState() {
    }

    public static void setActive(boolean value) {
        active = value;
    }

    public static boolean isActive() {
        return active;
    }

    public static void reset() {
        active = false;
    }
}
