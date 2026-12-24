package org.agmas.extraroles.mixin;

import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 4.5.0 的 SREPlayerPsychoComponent 只有私有字段 grantedPsychoWeapon，没有公开 getter。
 * 轮盘恶魔的返程快照需要识别本次 Psycho 发放的临时武器，避免赌局期间 Psycho 结束后
 * 又把已回收的球棍从快照里复制出来。
 */
@Mixin(SREPlayerPsychoComponent.class)
public interface SREPlayerPsychoComponentAccessor {
    @Accessor("grantedPsychoWeapon")
    Item extraRoles$getGrantedPsychoWeapon();
}
