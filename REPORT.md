# 软件工程实践一阶段报告

个人仓库：[touch-ty/world-of-zuul-1-template](https://github.com/touch-ty/world-of-zuul-1-template)。

截至 2026 年 12 月 15 日，已完成命令分派改进、房间物品展示和连续返回。Codex 在 12 月 3 日协助生成了扩充草稿，随后协助整理代码、测试和技术说明。房间物品与 `look` 于 12 月 10 日验证，移动历史与 `back` 于 12 月 15 日验证。个人运行记录、工时和学习总结待本人补充。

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

`CommandWords` 用 `LinkedHashMap<String, CommandHandler>` 注册命令，保持帮助信息顺序。`Parser`、帮助显示、执行分派共用注册表。`Game` 通过方法引用注册 `go`、`help`、`quit`、`look` 和 `back`。

```mermaid
classDiagram
    Main ..> Game : 启动
    Game --> Parser : 输入解析
    Game --> CommandWords : 注册和分派
    Parser --> CommandWords : 校验名称
    Parser ..> Command : 生成
    CommandWords --> CommandHandler : 保存处理器
    CommandHandler ..> Command : 执行参数
    Game --> Player : player
    Game ..> Room : 创建地图
    Player --> "1" Room : currentRoom
    Player --> "0..*" Room : history
    class Player {
        -String name
        +getCurrentRoom() Room
        +move(String) boolean
        +back() boolean
    }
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

## 连续返回与移动历史

原来的 `Game` 只记得当前位置。玩家从不同方向进入同一房间时，仅靠该房间的出口无法确定来路。现在由 `Player` 保存当前位置和每次成功移动前所在的房间。每个玩家有自己的历史，地图中的房间可以共享。

`go` 先查找出口。找到出口后，`Player.move` 把原房间压入栈中，再更新位置。`back` 取出栈顶房间作为当前位置。返回这一步不会再写入历史，否则玩家会在两个房间之间来回跳转。历史保存房间引用，因此即使没有反向出口也能返回。每次压栈和出栈的均摊时间为 O(1)，空间随尚未回退的步数增长。

下面的路线可以在游戏中逐行输入。历史一栏从左到右按访问先后排列，最右边是下次返回的目的地。

| 输入 | 当前位置 | 移动历史 | 结果 |
| --- | --- | --- | --- |
| `go south` | 实验室 | 校门外 | 显示 laptop |
| `go east` | 办公室 | 校门外、实验室 | 显示 printer |
| `back` | 实验室 | 校门外 | 再次显示 laptop |
| `go west` | 实验室 | 校门外 | 没有这个出口 |
| `back now` | 实验室 | 校门外 | 提示 `Usage: back` |
| `look` | 实验室 | 校门外 | 仍能看到 laptop 和 4000 g |
| `back` | 校门外 | 空 | 显示 key 和 book |
| `back` | 校门外 | 空 | 提示 `There is no previous room.`，可以继续游戏 |

如果通过 `go south`、`go north` 绕回校门外，历史中仍有两步。此时执行 `back` 会回到实验室。只有栈为空时才无法返回。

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
mvn -B -ntp clean verify
java -jar target/world-of-zuul-1.0.0.jar
```

12 月 15 日在 Windows 的纯英文临时路径中构建本阶段版本，Maven 3.9.9 使用 JDK 24.0.2，编译目标为 Java 17。共 43 项测试全部通过，Javadoc 严格检查通过。可执行 JAR 按上表路线运行成功。详细操作见 [开发记录](docs/DEVELOPMENT.md)。

JaCoCo 的 JUnit 报告记录行覆盖率 98.21%（165/168），分支覆盖率 100%（60/60）。未覆盖的三行位于 `Main.main` 和 `Game` 无参构造方法，另行运行 JAR 的结果未计入覆盖率。执行构建后可打开 `target/site/jacoco/index.html` 查看详情。此前 Windows 中文路径下未生成预期数据文件的问题仍待处理。

| 测试类 | 用例数 | 验证内容 |
| --- | --- | --- |
| CommandTest | 2 | 命令值对象 |
| ParserTest | 6 | 分词、输入结束和注册表扩展 |
| GameTest | 9 | 移动、帮助、退出、无效输入、连续返回和房间展示 |
| PlayerTest | 7 | 单向出口、岔路、重复经过起点、移动失败、历史隔离与初始状态 |
| ItemTest | 7 | 名称、描述、重量边界 |
| RoomTest | 7 | 出口、多个物品、重名保护、快照及重量溢出 |
| LookTest | 5 | 当前房间、连续查看、多余参数及帮助列表 |

## 后续工作

下一阶段将复核背包和负重草稿，验证 `take`、`drop`、`drop all` 与 `items`，重点检查移动和返回后物品的位置与总重量。学生个人耗时、需求取舍与学习总结应依据本人实际活动补充。
