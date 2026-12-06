# MoBoxGame-Hunter

MoBoxGame 猎人游戏插件，目标服务端固定为 Spigot 1.16.1，单服务器单房间。

## 功能

- 配置化等待、倒计时、人数和比例分配。
- 猎人指南针追踪、逃亡者雷达预警、队伍伤害开关。
- 猎人重生与保护规则、逃亡者淘汰、8 位 matchId 断线重连校验。
- PLAYER_LEAVE_GAME 主动离开处理，避免 `/lobby` 后被错误恢复。
- 末影龙与全灭胜负判定、积分结算、VIP 倍率、GameFinished 消息。
- Lib MOTD 房间状态、BungeeCord 返回大厅、管理命令与 Tab 补全。

## 构建

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
```

默认使用工作区仓库 `..\.m2repo`，要求先安装 `MoBoxGame-Lib`、`MoBoxGame-Level` 和 `MoBoxGame-VIP` 的本地 Maven 坐标。Hunter JAR 不再打包 Lib，部署时必须同时安装 `MoBoxGame-Lib-Spigot` 共享插件。

## 参考

- 总体开发规划：`../Plan/总体开发规划.md`
- 插件开发文档：`../Plan/MoBoxGame-Hunter-开发文档.md`