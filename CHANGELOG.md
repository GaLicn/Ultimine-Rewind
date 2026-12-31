# Changelog

## [2.1.1]

### Fixed / 修复
- 修复与 FTB Ultimine `2101.1.16` 及更新版本不兼容导致的 `InvalidMixinException`
  - Fixed `InvalidMixinException` when using FTB Ultimine `2101.1.16` or newer.
- 适配 FTB Ultimine 新版连锁采集流程，恢复记录现在从实际连锁处理过程捕获方块快照
  - Adapted to the new FTB Ultimine chain-mining flow so rewind snapshots are captured during the actual operation.

### Changed / 变更
- 更新 FTB Ultimine 至 `2101.1.17`，同时更新 FTB Library 与 Architectury 依赖
  - Updated FTB Ultimine to `2101.1.17`, along with the FTB Library and Architectury dependencies.
- 将最低支持的 FTB Ultimine 版本调整为 `2101.1.16`
  - Raised the minimum supported FTB Ultimine version to `2101.1.16`.

## [2.0.0]

### Added / 新增
- 新增自适应恢复材料界面，可显示方块数量、材料种类与完整的所需材料列表，并支持滚动浏览
  - Added a responsive restoration-material screen that displays block count, material types, and the full required-material list with scrolling support.
- 每名玩家现在最多保留最近 5 次连锁采集的撤回记录
  - Each player can now retain up to their 5 most recent Ultimine rewind records.

### Changed / 变更
- 背包中材料充足时，按下 `Ctrl + Z` 会直接执行撤回并自动扣除材料；只有材料不足时才打开材料补充界面
  - When the player has enough materials, pressing `Ctrl + Z` now rewinds immediately and consumes the materials automatically; the material-supply screen only opens when materials are missing.
- 撤回材料统计与消耗改为按物品及其组件精确匹配，提升对带有数据的模组物品的兼容性
  - Rewind material counting and consumption now precisely match items and their components, improving compatibility with modded items carrying data.
- 撤回快捷键改为原生组合键映射，默认显示并使用 `Ctrl + Z`，且可在控制设置中重新绑定
  - The rewind shortcut now uses a native key-chord mapping, displays and defaults to `Ctrl + Z`, and can be rebound in Controls.
