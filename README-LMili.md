# WorldGuardExtraFlags — LMili 适配版

- 原仓：https://github.com/aromaa/WorldGuardExtraFlags （depth-1 克隆，`.git` 已删）
- 协议：MIT（Copyright (c) 2016 isokissa3），原文保留在 `LICENSE.txt`
- 上游版本：4.2.5-SNAPSHOT

## 改动

调度适配层复制自 LMili-Plugin-Template `universal` 模板，位于
`WG/src/main/java/net/goldtreeservers/worldguardextraflags/lmili/scheduler/`
（WG 模块是 Spigot 模块的 compile 依赖，最终 shade 进插件 jar）。
在模板基础上扩展了 `runAsyncRepeating`、`runDelayedForEntity`、
`runRepeatingForEntity`、`cancelAll`（任务跟踪）和
`SelfCancellableRunnable`；`PlatformDetector.createAdapter` 按插件缓存，
各调用点共享同一适配器。LMili 上全部走统一调度（`Mili.scheduler()`），
不自建线程；Folia 走区域/实体调度，Bukkit/Paper 走 BukkitScheduler。

原有 4 处 `BukkitRunnable/runTask*` 全部改走适配层：

- `PlayerListener` 游戏模式变更后恢复飞行状态：`runForEntity(player, …)`
- `WorldGuardUtils` 传送防循环元数据清理：`runForEntity(player, …)`
- `PlaySoundsFlagHandler` 区域声音循环：`runRepeatingForEntity(player, …)`，
  取消时仍 `stopSound`（包装 `Cancellable` 保留原语义）

其他：

- 主类 `onEnable` 初始化 `scheduler`，新增 `onDisable` 调 `cancelAll()`
- `Spigot/src/main/resources/lmili.json`：id `aromaa.worldguardextraflags`、
  type `plugin`、trust `LOCAL`、声明 `mainClass`（通用插件供 LMili 检查）
- `plugin.yml` 加 `folia-supported: true`、`mili-supported: true`
- `WG/pom.xml` 加 provided 依赖 paper-api 1.21.4-R0.1-SNAPSHOT（Folia 调度类型）
  与 lmili-api 26.2-R0.3（统一调度 API），及 papermc 仓库；运行时由服务端提供，
  适配器类仅在平台检测通过后加载
- 编译版本 21 → 25：lmili-api 类文件为 Java 25，适配层引用它必须用 JDK 25 编译；
  因此本适配版要求 Java 25 运行时（LMili 本身即 Java 25）

未改：WorldGuard/WorldEdit/ProtocolLib 集成逻辑、flag 定义、bStats。
注意 WorldGuard 本身在 LMili/Folia 上的区域线程安全性不在本适配范围。

## 验证

- 项目构建（Maven 3.9.11 + JDK 25.0.5.1+2，`mvn -DskipTests package`）：
  **未完成** —— 本机 Maven 无法访问 Maven Central（直连超时、代理 wagon 卡死），
  在解析 `maven-resources-plugin` 阶段失败，未进入编译。与代码无关，
  需在能访问 Central 的环境重跑。
- javac 适配层验证：通过。8 个适配层源文件以
  `lmili-api-26.3-R0.2.jar`（含 Bukkit/Folia 类型）+ annotations + adventure-api
  为 classpath 编译，生成 14 个 class，无错误。
- 全源码语法解析：46 个 `.java` 文件 parse 0 错误（仅语法，不含类型检查）。
- 静态检查：适配层外无 `BukkitRunnable`/`BukkitScheduler`/`runTask*` 残留，
  无 `new Thread`/`Executors` 自建线程。
- 未做：LMili/Folia/Bukkit 实机运行验证。
