# SRE Cowboy & Roulette Devil

第三套独立扩展模组，把 RicordRailExpress 中的两个职业完整移植到 StarRailExpress 4.5.0 的扩展接口上：

- **西部牛仔（Cowboy）** — ID `sre_cowboy_roulette_devil:niuzai_juedouba`（path 仍为 `niuzai_juedouba`）
  - 警长阵营、左轮手枪起手、雪茄商店（可选安装 `watheextraitems` 时提供）
  - 背包选人 → 消耗金币 → 传送到临时决斗场 → 5 秒准备、40 秒对决、延迟处决
  - 场地状态/背包/位置/冷却快照恢复；决斗内仅左轮、无限体力、夜视、互可见
  - 误杀平民由本体小脑惩罚处理；领域内跳过列车环境处死判定
- **轮盘恶魔（Roulette Devil）** — ID `sre_cowboy_roulette_devil:roulette_devil`
  - 恶魔种子、欲望显现、轮盘赌局三个技能，独立胜利条件与胜场统计
  - 黑室生成、专属赌桌、9 种轮盘道具、轮盘 UI/HUD/桌面渲染、音效与受击镜头扰动
  - 常态无敌、子弹/技能不可选中、不可拾取掉落物、黑烟显隐、蓝色杀手直觉
  - 低理智/成熟种子选人、同目标 90 秒冷却、种子消耗、败者残疾、会议期间暂停
  - 亡命徒/难民事件期间的暂停与恢复、跨局/重连背包恢复
  - 恶魔语音（0.85 音高，界面文本仍走原版聊天乱码）、专属心情旗帜

## 与本体 4.5.0 的衔接

扩展模组**不修改** StarRailExpress 本体，全部通过 Fabric 扩展点或 Mixin 实现：

- 两个职业使用扩展模组自己的命名空间注册；path 与原版一致，因此公告、角色介绍等按 path 的翻译键可以共用。
- 由于本体 4.5.0 没有 Ricord 版的新赌桌与轮盘道具，本模组以
  `sre_cowboy_roulette_devil:devil_roulette_table`、`sre_cowboy_roulette_devil:roulette_*` 等独立注册，不覆盖本体旧版普通赌桌。
- 射程/子弹/技能目标过滤、技能入参、无敌保护、状态栏与领域边界等，用 Mixin 挂到本体 4.5.0 对应的公共入口。
- 所有翻译在 `assets/sre_cowboy_roulette_devil/lang/` 下提供 `zh_cn` / `en_us` / `zh_tw`。
- 本模组只需要 StarRailExpress 本体；Wathe Extra Items 的雪茄是可选兼容项。

## 构建

与仓库里其他工程一致，需要两个仅编译依赖放到本目录的 `libs/`：

- `libs/star_rail_express-4.5.0-dev.jar`：StarRailExpress 的 **dev（named mappings）jar**（本体工程 `build/devlibs/starrailexpress-4.5.0-dev.jar`），不是重映射后的生产 jar。
- `libs/wathe-1.3.2.jar`：需要与 named mappings 匹配的 Wathe 编译 jar（例如本模组编译时对应 Loom 重映射后的 1.3.2 dev jar）。

然后运行：

```powershell
.\gradlew.bat build
```

产物为 `build/libs/sre_cowboy_roulette_devil-1.0.0.jar`。运行期由服务器已有的 StarRailExpress 本体提供 API 和资源。
