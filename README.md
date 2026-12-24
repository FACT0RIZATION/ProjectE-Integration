## 中文 Fork 改动说明（E2E-E 定制版）

### 1. 本 Fork 简介

本仓库基于上游 `ProjectE-Integration`（Minecraft `1.12.2`，基线 `3.1.0`），主要面向 *Enigmatica 2: Expert - Extended (E2E-E)* 等高魔改整合包，针对 EMC 塌缩（分母爆炸/归零）、机器配方映射异常及模组兼容性问题进行修复与适配。下方保留了上游原项目的说明、模组列表与授权信息。

### 2. 代码层修复清单（以仓库实际源码为准）

- **Immersive Engineering（沉浸工程）** — `PluginImmersiveEngineering` / `MetalPressMapper`、`MultiBlockRecipeMapper`：
  - `MetalPressMapper` 改为直接继承 `PEIMapper`，对空配方/空输出/空输入增加保护，并在调用 `addRecipe` 时剔除不消耗的模具（`recipe.mold`）。
  - `MultiBlockRecipeMapper` 对 `getItemInputs()` / `getFluidInputs()` 增加空值与空列表保护，避免 NPE。
- **Tinkers' Construct（匠魂）** — `PluginTConstruct`：
  - 浇筑配方过滤空输出与无效流体，仅在 `recipe.consumesCast()` 且铸模输入非空时将铸模作为消耗品加入转换，避免不消耗铸模被计入成本。
  - 熔炼配方增加空对象、空流体与空输入列表保护。
- **NuclearCraft: Overhauled（核电工艺重制版）** — `PluginNuclearCraftOverhauled`：
  - 通过反射/安全查找注册各配方处理器（`addHandlerMapper`），降低版本差异导致的启动异常。
  - 过滤概率低于 `100%` 的产物（`IChanceItemIngredient` / `IChanceFluidIngredient`）。
  - 跳过同时包含物品输出与流体输出的混合多产物配方（堆叠数与 mB 不可通约）。
- **Extra Utilities 2（更多实用设备 2）** — `PluginExtraUtils2`（新增插件，纯反射无硬依赖）：
  - 基于反射探测并读取共振仪（Resonator）静态配方列表（无 compile 期依赖），候选类名依次为 `ResonatorRecipes`、`TileResonator`（`tile` / `tiles` 包）、`ResonatorRecipe`。
  - 默认开启 `extrautils2` 分段下的 `B:enable_resonator_mapper=true`，支持在配置文件中单独关闭。
  - 首版仅映射单输入物品 -> 单输出物品配方，并对空输入、空输出、数量 `<= 0` 及非 `ItemStack` 对象做空值与异常防护；若未定位到注册表或单条配方异常，输出警告日志且不崩溃。
- **QMD（量子力学动力学）** — `PluginQMD`（新增插件，纯反射无硬依赖）：
  - 基于反射读取 `lach_01298.qmd.recipes.QMDRecipes`，无需引入 QMD 编译期依赖。
  - 默认开启：`cell_filling`、`liquefier`、`vacuum_chamber_heating`。
  - 默认关闭（可在配置中手动开启）：`irradiator`、`target_chamber`、`mass_spectrometer`、`nucleosynthesis_chamber`、`neutral_containment`、`decay_chamber`、`collision_chamber`、`beam_dump`、`ore_leacher`。
  - 跳过无有效物品/流体输入、概率低于 `100%` 及物品-流体混合多产物配方。
  - 刻意跳过非配方处理器：`accelerator_source`、`accelerator_cooling`、`liquefier_coolant`、`irradiator_fuel`。
- **Industrial Craft 2（工业时代 2）** — `PluginIndustrialCraft`：
  - 为 `MachineMapper` 捕获 `UnsupportedOperationException`，防止部分不支持 `getRecipes()` 的管理器导致崩溃。
  - 将 `Macerator` 与 `Advance Recipe` 设为默认关闭（详见下方“默认配置变更说明”）。
- **Botania（植物魔法）** — `PluginBotania`：
  - 修复白雏菊配方中 `Block` 与流体方块（`FluidRegistry.lookupFluidForBlock`）的转换问题，补充空状态与空 `ItemStack` 防护。
- **Mekanism（通用机械）** — `PluginMekanism`：
  - 修复气体与流体互转时直接传入 `Fluid` 对象的问题，改为传入 `FluidStack` 并补充空值检查。
- **Chisel（凿子）** — `PluginChisel`：
  - 增加注册表、变种分组及变种 `ItemStack` 的空值与数量（`< 2`）检查。
- **Extended Crafting（拓展合成）** — `PluginExtendedCrafting`：
  - 通过反射兼容不同版本的配方管理器接口，并对 `Ingredient` / `List` 输入增加安全解包与空值过滤。
- **Draconic Evolution（龙之研究）** — `PluginDraconicEvolution`：
  - 聚合合成配方增加空配方、空催化剂与空输出保护，并捕获单条配方异常防止整个 Mapper 失败。
- **Thaumcraft（神秘时代）** — `PluginThaumcraft`：
  - 显式将 `IArcaneRecipe` 强转为 `IRecipe` 调用输出与原料获取方法，修复兼容性异常。
- **核心工具与构建** — `ApplyOnlyIf`、`build.yml`、`build.gradle`：
  - 完整实现 `@OnlyIf` 的 `versionStartsWith`、`versionEndsWith`、`version` 范围校验与容错。
  - CI 构建流程启用 `reobfJar`，并修复已失效的 Maven 仓库地址。

### 3. 默认配置变更说明

以下 8 个 Mapper 在首次生成 `config/projecteintegration.cfg` 时默认改为 `false`（均沿用仓库现有的 `PEIMapper(..., disabledByDefault = true)` 机制实现，完整保留注册逻辑与配置项）：

```text
ic2 {
    B:enable_advance_recipe_mapper=false
    B:enable_macerator_mapper=false
}

tconstruct {
    B:enable_alloy_mapper=false
    B:enable_basin_mapper=false
    B:enable_melting_mapper=false
    B:enable_table_mapper=false
    # enable_drying_mapper 保持默认 true
}

mekanism {
    B:enable_precisionsawmill_mapper=false
}

thermalexpansion {
    B:enable_insolator_mapper=false
    # enable_pulverizer_mapper 与 enable_smelter_mapper 保持默认 true
}
```

- **默认关闭原因**：
  - `ic2`（`Macerator` / `Advance Recipe`）：在 E2E-E 等高魔改整合包中会引入废料/化肥自循环，导致全局染料及衍生组件（如 `aeadditions:storage.component:7` / `1k-ME 气体存储组件`）出现分母 `2594073385365405696` 的 EMC 塌缩。实测关闭后相关 `EMC Exploit` 计数从 `297` 归零。
  - `tconstruct`（`Alloy` / `Basin` / `Melting` / `Table`）、`mekanism`（`PrecisionSawmill`）、`thermalexpansion`（`Insolator`）：实机完全重启验证默认开启时会导致 `54043195528445952` 等指数级 EMC 塌缩；与上述 IC2 两项一并设为 `false` 后，`debug.log` 中所有分母型 `EMC Exploit` 警告归零。
- **手动开启方式**：如需恢复任意一项，可直接在 `config/projecteintegration.cfg` 对应分段中将该项改回 `true` 后重启游戏。
- **重要升级提示**：Forge 不会自动覆盖磁盘上已存在的旧版 `config/projecteintegration.cfg`。已有存档/旧配置的玩家更新 Jar 后，请先**备份并删除旧的 `config/projecteintegration.cfg`** 再启动游戏，才能生成包含最新默认值的配置文件。

### 4. 已知待排查项（TODO）

- 粘土 / 砖块 / 硬化粘土链路（`minecraft:clay` / `minecraft:brick` / `minecraft:brick_block` / `minecraft:hardened_clay`）的分母 `59049` / `6561` EMC 塌缩仍在排查中，本轮未做硬编码绕过，将在后续版本跟进。

---

# ProjectE-Integration (PEI)
This mod will be the bridge between [ProjectE] and all ~~my~~ your favourite mods!    

## NOTE:
> I am currenty stumped by a road block for a while and I have been quite busy. Sadly this has resulted in halted progress.
> I will pick up the mod later.
    
PEI will be adding [ProjectE] conversion mapping support to these mods crafting mechanics.    
This means you will not have to manually set EMC for these mods recipes, instead, this mod will tell [ProjectE] about
these recipes and what they mean. This means you can use [ProjectE] built-in commands to setEMC and reloadEMC on the
fly without having to worry about having to manually set the EMC for all items affected.    
    
PEI will later on also be adding EMC to the mods Items that don't have emc assigned to it.    
    
## Mod Support:
Mod Support is split into separate plugin categories:  
  
### Crafting:  
  
- [ArmorPlus](https://www.curseforge.com/minecraft/mc-mods/armorplus): Workbench (Normal, High-Tech, Ultimate and Champion)  
- [Artisan Worktables](https://www.curseforge.com/minecraft/mc-mods/artisan-worktables)
- [Chisel](https://www.curseforge.com/minecraft/mc-mods/chisel): Group Variants
- [Extended Crafting](https://www.curseforge.com/minecraft/mc-mods/extended-crafting): Combination, Compressor, Ender Crafting Table and Tiered Crafting Table
- [Modular Machinery](https://www.curseforge.com/minecraft/mc-mods/modular-machinery): All machines, only supports Item and Fluids for now
  
### Legacy: Old Mod Support

- [NuclearCraft](https://www.curseforge.com/minecraft/mc-mods/nuclearcraft-mod)
 
### Library:

- [Charset Lib](https://www.curseforge.com/minecraft/mc-mods/charset-lib)
- [LibVulpes](https://www.curseforge.com/minecraft/mc-mods/libvulpes)
- [Reborn Core](https://www.curseforge.com/minecraft/mc-mods/reborncore)
  
### Magic:  

- [Astral Sorcery](https://www.curseforge.com/minecraft/mc-mods/astral-sorcery): Altar, Grindstone, Starlight Infusion
- [Blood Magic](https://www.curseforge.com/minecraft/mc-mods/blood-magic): Alchemy Array, Alchemy Table, Blood Altar and Tartaric Forge
- [Botania](https://www.curseforge.com/minecraft/mc-mods/botania): Elven Trade, Petal Apothacary, Pure Daisy, Mana Infusion and Rune Altar
- [Embers](https://www.curseforge.com/minecraft/mc-mods/embers): Alchemy, Melting, Mixing and Stamper
- [Embers Rekindled](https://www.curseforge.com/minecraft/mc-mods/embers-rekindled): Uses the same plugin for normal embers
- [ExtraBotany](https://www.curseforge.com/minecraft/mc-mods/extrabotany): Pedestal
- [Mystical Agriculture](https://www.curseforge.com/minecraft/mc-mods/mystical-agriculture): Seed Reprocessor
- [Psi](https://www.curseforge.com/minecraft/mc-mods/psi)
- [Thaumcraft](https://www.curseforge.com/minecraft/mc-mods/thaumcraft): Arcane, Crucible and Infusion
  
### Misc:  
  
- [Avaritia](https://www.curseforge.com/minecraft/mc-mods/avaritia-1-10): Exteme Crafting Table and Compressor  
- [Pam's HarvestCraft](https://www.curseforge.com/minecraft/mc-mods/pams-harvestcraft): Grinder, Presser, Water Filter and Market
- [Tinkers Construct](https://www.curseforge.com/minecraft/mc-mods/tinkers-construct): Alloying, Drying and Melting
- [Woot](https://www.curseforge.com/minecraft/mc-mods/woot)  
  
### Rocketry:

- [Galacticraft](https://micdoodle8.com/mods/galacticraft): Circuit Fabricator, Compressor and NASA workbench.
  
### Tech:  
  
- [Actually Additions](https://www.curseforge.com/minecraft/mc-mods/actually-additions): Crusher, Atomic Reconstructor, Empowerer
- [Applied Energistics](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2): Condenser, Fluix Crystals, Grindstone, Inscriber and Purfication Crystals
- [Calculator](https://www.curseforge.com/minecraft/mc-mods/calculator)
- [Compact Machines](https://www.curseforge.com/minecraft/mc-mods/compact-machines): Miniaturization  
- [Draconic Evolution](https://www.curseforge.com/minecraft/mc-mods/draconic-evolution): Fusion
- [EnderIO](https://www.curseforge.com/minecraft/mc-mods/ender-io): Alloy Smelter, Sag Mill, Slice and Splice, Vat and Soul Binder
- [Forestry](https://www.curseforge.com/minecraft/mc-mods/forestry): Carpenter, Fabricator, Fermenter, Moistener, Squezzer and Still
- [GregTechCE](https://www.curseforge.com/minecraft/mc-mods/gregtechce)
- [Immersive Engineering](https://www.curseforge.com/minecraft/mc-mods/immersive-engineering): Blast Furnace, Coke Oven, Crusher, Enginner Workbench, Kiln and Metal Press
- [Industrial Craft](https://www.curseforge.com/minecraft/mc-mods/industrial-craft): Blast Furnace, Block Cutter, Centrifuge, Compressor, Extractor, Macerator, Metal Former, Ore Washer, Electrolyzer and Fermenter
- [Mekanism](https://www.curseforge.com/minecraft/mc-mods/mekanism)
- [NuclearCraft: Overhauled](https://www.curseforge.com/minecraft/mc-mods/nuclearcraft-overhauled)
- [PneumaticCraft: Repressurized](https://www.curseforge.com/minecraft/mc-mods/pneumaticcraft-repressurized): Amardon, Assembly, Explosion Crafting, Heat Frame Cooling, Pressure Chamber, Refinery, Thermopneumatic Processing Plant
- [Tech Reborn](https://www.curseforge.com/minecraft/mc-mods/techreborn): Rolling Machine
- [Thermal Expansion](https://www.curseforge.com/minecraft/mc-mods/thermal-expansion): All Machines
   
## Compatibility: Special support for other mods

- [CraftTweaker](https://www.curseforge.com/minecraft/mc-mods/crafttweaker) See the [wiki] for more info
    
## Lore:
This mod was inspired by [Expanded Equivalence] and was started because I tried to work on [Expanded Equivalence] by
decided it would be better to make a separate mod that does everything without Core Modding.    
    
## Issues/Suggestions:    
 - Issues and Suggestions must be made on the GitHub Repo Issue tracker    
- Any comments with issues and/or suggestions will be ignored. (In fact. Comments have been disabled for this reason)    
    
#### Known (Currently) Unfixable Bugs:
 - Some items with subtypes don't seem to be working properly

## Development

I do not have a proper maven setup yet (just don't think I will need one).
I do support JitPack though.

```groovy
repositories {
    maven { url 'https://jitpack.io' }
}

dependencies {
    provided 'com.tagnumelite:ProjectE-Integration:3.0.0:api'
}
```

## Permissions:    

You may include this in a private or public modpack as long as you give credit.
You don't need to ask for permission.

[wiki]: https://github.com/TagnumElite/ProjectE-Integration/wiki
[ProjectE]: https://www.curseforge.com/minecraft/mc-mods/projecte
[Expanded Equivalence]: https://www.curseforge.com/minecraft/mc-mods/expanded-equivalence
