package org.agmas.redpriest;

/**
 * 标记当前服务端线程是否正在处理红祭司的刀命中包。
 * 命中音效是播放被击中者身上的，没有凶手信息，所以用这个上下文让声音混入层能静音。
 */
public final class RedPriestSoundContext {

    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private RedPriestSoundContext() {
    }

    public static void enter() {
        DEPTH.set(DEPTH.get() + 1);
    }

    public static void exit() {
        DEPTH.set(Math.max(0, DEPTH.get() - 1));
    }

    public static boolean isActive() {
        return DEPTH.get() > 0;
    }
}
