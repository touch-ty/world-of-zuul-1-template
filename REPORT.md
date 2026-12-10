# 软件工程实践一阶段报告

个人仓库：[touch-ty/world-of-zuul-1-template](https://github.com/touch-ty/world-of-zuul-1-template)。

本报告截至 2026 年 12 月 10 日，说明命令结构改进与第一个功能扩充的实际实现。12 月 3 日已由 Codex 协助生成扩充预研草稿，本阶段从草稿中整理房间物品与 `look` 功能并验证。代码、测试与技术说明由 Codex 协助，学生个人运行记录、工时和学习总结尚待本人补充。

## 原始工程结构

模板包含六个类。`Main` 创建游戏，`Game` 建立地图并组织循环，`Parser` 把输入转换为 `Command`。`CommandWords` 判断命令是否合法，`Room` 保存房间描述与出口。

```mermaid
classDiagram
    Main ..> Game : 启动
    Game --> Parser : 读取输入
    Game --> Room : 当前位置
    Parser --> CommandWords : 校验名称
    Parser ..> Command : 生成
    Game ..> Command : 执行
    Room --> Room : 出口
```

原始 `Game.processCommand()` 用 if 分支分派命令。新增命令需要同时修改命令名称列表和分派代码，容易漏改。原始解析器还会忽略第三个单词，输入流结束时会抛出异常。12 月 3 日已通过注册表、严格分词和输入结束检查处理这些问题。

## 当前结构与设计

`CommandWords` 用 `LinkedHashMap<String, CommandHandler>` 注册命令，保持帮助信息顺序。`Parser`、帮助显示、执行分派共用注册表。`Game` 通过方法引用注册 `go`、`help`、`quit` 和 `look`。

```mermaid
classDiagram
    Main ..> Game : 启动
    Game --> Parser : 输入解析
    Game --> CommandWords : 注册和分派
    Parser --> CommandWords : 校验名称
    Parser ..> Command : 生成
    CommandWords --> CommandHandler : 保存处理器
    CommandHandler ..> Command : 执行参数
    Game --> Room : currentRoom
    Room --> Room : exits
    Room "1" o-- "0..*" Item : items
    class CommandHandler {
        <<interface>>
        +execute(Command) boolean
    }
    class Item {
        -String name
        -String description
        -int weight
        +getDisplayString() String
    }
    class Room {
        +addItem(Item) boolean
        +getItems() List
        +getTotalWeight() long
        +getLongDescription() String
    }
```

## 房间物品与 look

新增不可变 `Item`，保存名称、描述和整数克重量。名称限定为小写单词，可带数字、下划线和连字符。`all` 为后续命令预留。空描述与负重量会被拒绝，零重量有效。

`Room` 保存任意数量的物品。同一房间不能加入重复名称，避免无提示覆盖。查询物品列表时返回不可修改的快照。总重量用 `long` 累加，避免多个大重量物品相加时发生整数溢出。

`look` 显示当前房间的位置、出口、每件物品的名称、描述、重量和房间物品总重量。该命令不改变位置与物品。输入多余参数时显示 `Usage: look`。房间描述在欢迎和移动后也会显示物品。

初始地图与出口保持模板设置。物品分配如下：

| 房间 | 物品 | 重量 |
| --- | --- | --- |
| 校门外 | key、book | 100 g、2000 g |
| 阶梯教室 | chalk | 200 g |
| 校园酒吧 | mug | 500 g |
| 计算机实验室 | laptop | 4000 g |
| 管理办公室 | printer | 9000 g |

## 验证方法

在项目根目录编译并运行，要求 JDK 17 或更高版本：

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 --release 17 -d out src/cn/edu/whut/sept/zuul/*.java
java -cp out cn.edu.whut.sept.zuul.Main
```

依次输入 `help`、`look`、`go south`、`look`、`look now`、`quit`。校门外应显示 2100 g，实验室应显示 4000 g。`look now` 应提示用法并允许继续游戏。

Maven 测试与打包命令如下：

```shell
mvn -B -ntp -Djacoco.skip=true clean verify
```

当前 Windows 中文路径存在 JaCoCo 输出路径问题，本阶段暂时跳过覆盖率采集，仅验证编译、JUnit 测试和打包，不宣称覆盖率达标。覆盖率问题保留到验证阶段处理。

2026-12-10 在独立阶段目录中执行上述 Maven 命令，32 项测试通过，无失败、错误或跳过，可执行 JAR 打包成功。Javadoc 的 `-Werror` 检查通过，打包后的交互流程也已运行验证。详细操作见 [开发记录](docs/DEVELOPMENT.md)。

| 测试类 | 用例数 | 验证内容 |
| --- | --- | --- |
| CommandTest | 2 | 命令值对象 |
| ParserTest | 6 | 分词、输入结束和注册表扩展 |
| GameTest | 5 | 原有移动、帮助、退出及无效输入 |
| ItemTest | 7 | 名称、描述、重量边界 |
| RoomTest | 7 | 出口、多个物品、重名保护、快照及重量溢出 |
| LookTest | 5 | 当前房间、连续查看、多余参数及帮助列表 |

## 后续工作

连续 `back`、玩家背包和负重功能目前有 12 月 3 日的本地预研草稿，尚未作为本阶段成果提交。后续按开发计划继续复核、调整和验证。学生个人耗时、需求取舍与学习总结应依据本人实际活动补充。
