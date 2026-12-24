package org.agmas.extraroles;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.agmas.extraroles.roulette.table.DevilRouletteTable;
import org.agmas.extraroles.roulette.table.DevilRouletteTableEntity;

/**
 * 轮盘恶魔黑室专用赌桌。
 *
 * <p>本体 4.5.0 已经注册了一张旧版 {@code noellesroles:devil_roulette_table}；
 * 为了不覆盖本体普通模式，这里使用扩展模组自己的命名空间注册新版赌桌，
 * 只在轮盘恶魔的黑室中使用。</p>
 */
public final class ExtraRolesBlocks {

    public static final Block DEVIL_ROULETTE_TABLE = Registry.register(
            BuiltInRegistries.BLOCK, ExtraRolesAddon.id("devil_roulette_table"),
            new DevilRouletteTable());

    public static final BlockEntityType<DevilRouletteTableEntity> DEVIL_ROULETTE_TABLE_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, ExtraRolesAddon.id("devil_roulette_table"),
            BlockEntityType.Builder.of(DevilRouletteTableEntity::new, DEVIL_ROULETTE_TABLE).build(null));

    private ExtraRolesBlocks() {
    }

    public static void init() {
        // 触发类加载并完成注册。
    }
}
