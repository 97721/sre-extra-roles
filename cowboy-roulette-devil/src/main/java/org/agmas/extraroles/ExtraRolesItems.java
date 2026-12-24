package org.agmas.extraroles;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import org.agmas.extraroles.roulette.minigame.RouletteItem;
import org.agmas.extraroles.roulette.minigame.RouletteToolItem;

/**
 * 轮盘赌桌专用道具。
 *
 * <p>这些物品不提供场外效果，只允许在赌桌操作区由服务端校验后消耗/使用；
 * 真正的结算仍由 {@code DevilRouletteTableEntity} 与 {@code DevilRouletteRound} 负责。</p>
 */
public final class ExtraRolesItems {

    public static final Map<RouletteItem, Item> ROULETTE_TOOLS = createRouletteTools();

    private ExtraRolesItems() {
    }

    private static Map<RouletteItem, Item> createRouletteTools() {
        Map<RouletteItem, Item> tools = new EnumMap<>(RouletteItem.class);
        for (RouletteItem kind : RouletteItem.values()) {
            tools.put(kind, Registry.register(BuiltInRegistries.ITEM,
                    ExtraRolesAddon.id("roulette_" + kind.id()),
                    new RouletteToolItem(kind)));
        }
        return Map.copyOf(tools);
    }

    public static void init() {
        // 触发类加载并完成注册。
    }
}
