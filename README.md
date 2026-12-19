# MoBoxGame-Hunter

MoBoxGame 猎人游戏插件，面向 Spigot 1.16.1，单服务器单房间。

当前发布版本：`0.2.0`。

玩家分为猎人与逃亡者。逃亡者需要在猎人的追击下进入末地并击杀末影龙；猎人需要阻止逃亡者，并通过消灭全部逃亡者获胜。

## 玩法

- 默认最少 3 人、最多 16 人；满足人数后默认开始 30 秒开局倒计时。
- 在线人数达到最大人数的 75% 时，倒计时会立即缩短为 15 秒。
- 等待阶段每 2 秒显示房间人数、最少人数和角色比例 Title。
- 等待玩家可通过快捷栏菜单选择期望成为猎人、逃亡者或保持未选择。
- 每位玩家拥有独立侧边栏，显示阶段、人数、阵营数量、等待/存活信息、matchId 和 MoBoxMC 底部标识。
- 持有 VIP 期望角色优先权限的玩家会优先满足角色偏好；未选择不占优先名额。
- 默认按 3:7 分配逃亡者和猎人，并保证双方至少各一人；分配时尽量尊重玩家偏好。
- 每局生成一个 8 位大写 Base36 比赛短 ID。
- 猎人使用追踪指南针定位最近的逃亡者，主动使用带冷却。
- 逃亡者接近猎人时收到雷达预警。
- 支持同阵营伤害开关和开局保护时间。
- 猎人可配置死亡重生或直接淘汰；逃亡者默认死亡淘汰。
- 逃亡者击杀末影龙获胜；猎人消灭全部逃亡者获胜。
- 支持世界白名单及猎/逃双方的下界、末地进入限制。
- 开局时发送通用规则说明和最终角色补充规则。
- 支持本局积分结算和可选 VIP 倍率。
- 支持断线重连、主动离开、MOTD 房间状态和返回大厅。

## 兼容性

| 项目 | 要求 |
|---|---|
| 服务端 | Spigot 1.16.1 |
| Java | Java 8 |
| 必需插件 | MoBoxGame-Lib |
| 菜单插件 | MoBoxGame-Menu（未安装时 Hunter 游戏主流程仍可用，但 GUI 入口禁用） |
| 可选积分插件 | MoBoxGame-Level |
| 可选 Tab 插件 | MoBoxGame-Tab（用于身份占位符） |
| 可选 VIP 插件 | MoBoxGame-VIP |
| 代理环境 | BungeeCord 或兼容代理，用于 MOTD 探测、重连和返回大厅 |
| 客户端版本 | 由 ViaVersion + ViaBackwards 统一处理，不在本插件中判断 |

没有 MoBoxGame-Level 时，本局积分只会在游戏内展示，不会写入积分账户。

没有 MoBoxGame-VIP 时，VIP 倍率按 `1.0` 处理。

## 安装与部署

1. 在 Spigot 1.16.1 服务端安装 Java 8。
2. 将共享插件 `MoBoxGame-Lib-Spigot` 放入 `plugins/`。
3. 将 `MoBoxGame-Menu.jar` 放入同一个 `plugins/`，用于角色偏好、身份/队伍、观战/返回和管理员调试菜单。
4. 将 `MoBoxGame-Hunter.jar` 放入同一个 `plugins/`。
5. 可选安装 `MoBoxGame-Level`、`MoBoxGame-VIP` 和 `MoBoxGame-Tab`。
6. 启动服务器，确认 Hunter 正常启用。
7. 修改 `plugins/MoBoxGame-Hunter/config.yml` 和 `messages.yml`。
8. 配置完成后重启服务器或执行 `/hunter reload`。

Hunter 依赖共享 Lib 插件。缺少 `MoBoxGame-Lib` 时 Hunter 不会启动。

在 BungeeCord 网络中，Proxy 需要处理 `PLAYER_CONNECT`、`PLAYER_LEAVE_GAME` 和 `RETURN_TO_LOBBY`，并把玩家送回大厅。

## 房间配置

首次启动后生成：

```text
plugins/MoBoxGame-Hunter/config.yml
plugins/MoBoxGame-Hunter/messages.yml
```

主要配置分组：

| 配置组 | 说明 |
|---|---|
| `room` | 房间号、游戏 ID、地图 ID 和显示名 |
| `game` | 人数、等待、倒计时、保护、结算和重置时间 |
| `roles` | 逃亡者与猎人比例 |
| `menus` | Hunter 全部箱子菜单总开关 |
| `waiting-menu` | 等待阶段期望角色菜单物品、槽位和选项物品 |
| `sidebar` | 玩家个人侧边栏开关和刷新间隔 |
| `spawns` | 等待点、观察点、猎人出生点和逃亡者出生点 |
| `worlds` | 世界白名单和角色维度权限 |
| `world-rules` | 等待/运行阶段的 PVP、难度和世界规则 |
| `compass` | 指南针发放、刷新和冷却 |
| `radar` | 雷达距离、扫描间隔和冷却 |
| `damage` | 队伍伤害和阶段伤害 |
| `respawn` | 猎人重生、保护与淘汰规则 |
| `reconnect` | 断线宽限、恢复保护和 Proxy matchId 校验 |
| `win` | 末影龙与全灭胜负条件 |
| `scoring` | 参与、击杀、胜利和 VIP 倍率 |
| `return` | 返回大厅开关和大厅服名 |
| `motd` | MOTD 和房间状态上报 |
| `debug-options` | 管理员调试和状态日志 |

等待人数与开局规则：
- `min-players` 默认 3，`max-players` 默认 16。
- `countdown-seconds` 默认 30。
- 在线人数达到 `max-players × countdown-shorten-percent` 时，当前倒计时若仍大于 `countdown-short-seconds`，会缩短到该值。
- 默认 75% 即 12 人，缩短后的倒计时为 15 秒。
- 低于阈值不会触发缩短；触发后本局倒计时保留缩短结果。
- 等待阶段的小标题包含当前人数、上限、最少开局人数和逃亡者比例。
- 开局时为每名玩家发送通用规则，再发送猎人/逃亡者专属补充规则。

出生点格式：

```text
世界名,x,y,z,yaw,pitch
世界名,x,y,z
```

同一角色可以配置多个出生点，开局时随机选择。

`spawns.snap-to-ground: true` 时，使用对应坐标的最高方块上方作为实际出生高度。

`worlds.allowed-worlds` 必须包含实际使用的世界名。未列入白名单的世界会在运行阶段被拦截。

`room.id`、`room.game-id`、`room.map-id` 会进入 MOTD 机器行，建议使用受控短标识。

## 通用菜单

Hunter 的箱子菜单统一由 `MoBoxGame-Menu` 提供，Hunter 只负责游戏状态和按钮业务。菜单打开、点击、拖拽、Shift 点击、数字键、关闭清理、分页和返回栈由 Menu 插件统一保护。

| 菜单 | 入口 | 说明 |
|---|---|---|
| 主菜单 | `/hunter menu` 或等待期快捷栏右键 | 身份、偏好、观战和管理员入口 |
| 期望角色 | `/hunter preferences` 或主菜单 | 选择猎人、逃亡者或保持未选择 |
| 队伍与身份 | `/hunter team` 或主菜单 | 分页查看本局玩家角色和状态 |
| 观战与返回 | `/hunter spectator` 或主菜单 | 查看观战状态并主动返回大厅 |
| 管理员调试 | `/hunter admin` 或主菜单 | 开始、终止、跳过、胜负、指南针和出生点调试 |

等待期快捷栏物品由 `waiting-menu.item` 和 `waiting-menu.slot` 配置；菜单三个选项槽位分别由 `waiting-menu.hunter-choice-slot`、`waiting-menu.runner-choice-slot` 和 `waiting-menu.none-choice-slot` 配置。`menus.enabled: false` 时不发放菜单物品并禁用所有 GUI 入口，但倒计时、角色分配和游戏流程不受影响。

如果 `MoBoxGame-Menu` 未安装、未提供 `MenuApi` 或 API 版本不兼容，Hunter 会记录警告并安全禁用所有 GUI 和等待菜单物品，不会伪造箱子界面。

## 命令

根命令为 `/hunter`，别名为 `/mbh`。

| 命令 | 权限 | 默认 | 说明 |
|---|---|---|---|
| `/hunter help` | `moboxgame.hunter.play` | true | 查看命令帮助 |
| `/hunter status` | `moboxgame.hunter.play` | true | 查看房间状态、当前 matchId 和倒计时 |
| `/hunter list` | `moboxgame.hunter.play` | true | 查看本局玩家、角色和状态 |
| `/hunter menu` | `moboxgame.hunter.play` | true | 打开 Hunter 主菜单 |
| `/hunter preferences` | `moboxgame.hunter.play` | true | 打开期望角色菜单（仅等待/倒计时） |
| `/hunter team` | `moboxgame.hunter.play` | true | 打开队伍与身份菜单 |
| `/hunter spectator` | `moboxgame.hunter.play` | true | 打开观战与返回大厅菜单 |
| `/hunter admin` | `moboxgame.hunter.admin` | op | 打开管理员调试菜单 |
| `/hunter start` | `moboxgame.hunter.admin` | op | 强制开始游戏 |
| `/hunter stop` | `moboxgame.hunter.admin` | op | 终止当前游戏 |
| `/hunter skip` | `moboxgame.hunter.admin` | op | 跳过当前倒计时或结算 |
| `/hunter role <玩家> <hunter\|runner\|spectator>` | `moboxgame.hunter.admin` | op | 修改玩家角色 |
| `/hunter reload` | `moboxgame.hunter.admin` | op | 重载配置和消息 |
| `/hunter debug status` | `moboxgame.hunter.admin` | op | 查看调试状态、人数和 matchId |
| `/hunter debug compass [玩家]` | `moboxgame.hunter.admin` | op | 重置指南针冷却 |
| `/hunter debug win <hunters\|runners>` | `moboxgame.hunter.admin` | op | 强制触发胜利结算 |
| `/hunter debug spawn <hunter\|runner\|spectator>` | `moboxgame.hunter.admin` | op | 传送到对应配置出生点 |
| `/hunter debug return` | `moboxgame.hunter.admin` | op | 请求将所有玩家返回大厅 |

## 权限

| 权限 | 默认 | 说明 |
|---|---|---|
| `moboxgame.hunter.play` | true | 使用玩家命令并进入 Hunter |
| `moboxgame.hunter.admin` | op | 使用管理命令和调试命令 |
| `moboxgame.hunter.role.vip-priority` | false | 角色分配时优先满足期望角色，`NONE` 不占优先名额 |

OP 仅通过服务端权限系统获得权限，不建议直接绕过 LuckPerms 管理。

## 重连与主动离开

### 断线重连

- 游戏运行中发生普通网络断线时，玩家进入 `RECONNECTING` 状态。
- 插件会保存当前比赛 ID、角色、位置、背包和对局状态。
- 宽限时间由 `reconnect.grace-seconds` 配置。
- 重连时必须同时满足：
  - 当前服务器比赛 ID 未变化。
  - Proxy 的 `PLAYER_CONNECT` 比赛 ID 与服务端一致。
  - 未超过重连宽限时间。
  - 玩家没有被主动离开或淘汰标记。
- 恢复后获得 `reconnect.protection-seconds` 的短暂保护。
- 超过宽限时间仍未返回时，按死亡/淘汰处理，并立即刷新胜负。

`reconnect.require-proxy-match-id: true` 时，Proxy 未提供 matchId 会拒绝恢复旧比赛。

### 主动离开

- `/lobby` 由 Proxy 统一拦截，Hunter 不重复注册同名命令。
- Proxy 会向 Hunter 发送 `PLAYER_LEAVE_GAME`。
- Hunter 收到后立即按主动离开/淘汰处理，不进入 `RECONNECTING`。
- 主动离开会立即刷新猎人与逃亡者的胜负条件。
- 之后被 Proxy 传回大厅时，不会再次恢复旧比赛或建立重连。

## Tab 身份占位符

安装并启用 `MoBoxGame-Tab` 后，Hunter 会自动通过 Bukkit ServicesManager 注册 `TabPlaceholderProvider` API 1.0。可用占位符：

| 占位符 | 示例 | 说明 |
|---|---|---|
| `{role}` | `猎人`、`逃亡者`、`观战`、`等待中` | 无颜色身份文本 |
| `{role_colored}` | `&c猎人`、`&a逃亡者`、`&7观战`、`&e等待中` | 带颜色身份文本 |
| `{role_id}` | `HUNTER`、`RUNNER`、`SPECTATOR`、`WAITING` | 机器可读身份 ID |

等待和倒计时阶段统一显示 `等待中 / WAITING`。开局后按最终角色显示；淘汰转为观战后实时显示 `观战 / SPECTATOR`。

推荐生产 Tab 名称格式示例：

```yaml
player-list:
  name-format: "{title_colored}{role_colored} &f{player} &7{ping}ms"
```

身份颜色、文字和侧边栏底部可在 `messages.yml` 中配置：

```yaml
tab:
  role-colored:
    hunter: "&c猎人"
    runner: "&a逃亡者"
    spectator: "&7观战"
    waiting: "&e等待中"

sidebar:
  footer: "&e=+[&e mc.moboxmc.cn &e]+="
```

`sidebar.footer` 始终作为 Hunter 侧边栏最后一行，默认不包含删除线样式。
## MOTD 与返回大厅

- 等待、倒计时、运行、结束和重置阶段会通过 MOTD 上报当前房间状态。
- MOTD 机器行使用 Lib 统一格式，并包含可选比赛短 ID。
- 返回大厅默认通过 Lib `RETURN_TO_LOBBY` 消息完成。
- BungeeCord `Connect` 仅作为关闭 Lib 返回路径后的兼容方案，默认关闭。

## 常见问题

### Hunter 启动后立即关闭

确认 `plugins/` 中同时安装了 `MoBoxGame-Lib-Spigot`。Hunter 依赖 `MoBoxGame-Lib`，缺少共享 Lib 时不会启动。

### 玩家断线后没有恢复角色

依次检查：

- 是否在 `reconnect.grace-seconds` 内重新进入。
- 当前 matchId 是否已经变化。
- Proxy 是否正确发送 `PLAYER_CONNECT`。
- `reconnect.require-proxy-match-id` 是否开启但 Proxy 未提供 matchId。
- 玩家是否已经主动离开或被淘汰。

### 玩家执行 `/lobby` 后被判定为断线重连

确认 Proxy 已接入 `PLAYER_LEAVE_GAME`，并在传送回大厅前发送给当前游戏服。

### 游戏结束后没有返回大厅

确认 Proxy 已处理 `RETURN_TO_LOBBY`。如果使用 BungeeCord `Connect` 兼容模式，需要关闭 Lib 返回路径并开启 `return.send-bungee-connect`。

### 修改配置后没有生效

安全配置可通过 `/hunter reload` 重载。正在进行的对局建议在等待阶段重载；协议通道、服务器 ID 和部署拓扑变更需要重启服务器。

### 等待菜单没有出现
检查 `menus.enabled`、`waiting-menu.enabled`、快捷栏槽位是否与其他物品冲突，以及玩家是否处于等待或倒计时阶段。确认 `MoBoxGame-Menu` 已启用并成功提供服务；菜单缺失时 Hunter 不会创建伪造 GUI。

### 菜单按钮没有反应
确认 Menu 插件已加载且控制台没有 `MenuApi` 或 Provider 注册错误。Hunter 会在 `/hunter reload` 时重新注册菜单；若 Menu 仍不可用，GUI 保持禁用并提示管理员。

### 侧边栏与服务器其他侧边栏冲突
Hunter 会为每位玩家创建独立 Scoreboard，并在退出、结算和停用时恢复服务器主 Scoreboard。若仍冲突，请确认生产环境没有强制覆盖个人侧边栏。

### 地图没有自动重置

第一版只负责游戏流程和玩家状态，不负责地图复制、回滚或世界重置。每局开始前需要由服务器管理流程准备固定地图。
