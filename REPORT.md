# 软件工程实践一阶段报告

我的项目仓库是 [touch-ty/world-of-zuul-1-template](https://github.com/touch-ty/world-of-zuul-1-template)。

这次实践中，我把游戏扩充分成三个阶段。第一阶段解决玩家进屋后能看到什么，第二阶段解决怎样沿原路返回，第三阶段再处理随身携带的物品。为了方便添加新命令，我先从命令分派方式入手。截至 2026 年 12 月 15 日，我在工具辅助下完成了命令结构改进和前两项扩充。`look` 和 `back` 分别在 12 月 10 日和 15 日通过了阶段验证。

## 原始工程结构

我以 `go south` 为例说明模板中六个类的分工。`Main` 启动游戏，`Game` 建立地图并进入命令循环。`Parser` 读到输入后，先用 `CommandWords` 判断 `go` 是否有效，再把 `go` 和 `south` 封装成 `Command`。最后，`Game` 向当前的 `Room` 查询南边的出口，决定能否移动。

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

原来的 `Game.processCommand()` 用一串 `if` 判断执行哪条命令。以新增 `look` 为例，只把名字加进 `CommandWords`，解析器就能认出它，但游戏仍然不知道该执行什么动作。原解析器还会忽略第三个单词，输入流结束时会抛出异常。12 月 3 日的改动统一了命令注册，限制了输入的单词数，也补上了输入结束检查。

## 当前结构与设计

我希望每条命令的名字和动作只需登记一次。在当前实现中，`Game` 通过方法引用注册 `go`、`help`、`quit`、`look` 和 `back`。例如，`commands.register("back", this::back)` 把命令名和处理方法关联起来。`CommandWords` 用 `LinkedHashMap<String, CommandHandler>` 保留注册顺序，解析器、帮助列表和执行逻辑共用同一张表。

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

我把物品本身的信息和物品所在的位置分开。`Item` 只保存名称、描述和以克为单位的整数重量，创建后这些属性就固定了。名称用小写单词，可以包含数字、下划线和连字符。`all` 留给后续命令使用。物品描述不能为空，重量可以是零，不能是负数。

`Room` 保存任意数量的物品。同一房间不能加入重复名称，避免无提示覆盖。查询物品列表时返回不可修改的快照。总重量用 `long` 累加，避免多个大重量物品相加时发生整数溢出。

`look` 显示当前房间的位置、出口、每件物品的名称、描述、重量和房间物品总重量。该命令不改变位置与物品。输入多余参数时显示 `Usage: look`。房间描述在欢迎和移动后也会显示物品。

地图保留了模板中的五个房间和原有出口，六件物品分布在这些房间里。

| 房间 | 物品 | 重量 |
| --- | --- | --- |
| 校门外 | key、book | 100 g、2000 g |
| 阶梯教室 | chalk | 200 g |
| 校园酒吧 | mug | 500 g |
| 计算机实验室 | laptop | 4000 g |
| 管理办公室 | printer | 9000 g |

## 连续返回与移动历史

从校门外向南走，或从办公室向西走，都会到达实验室。只知道玩家在实验室，无法判断 `back` 应该把玩家带回哪里。因此，我把来路看作玩家自己的状态。`Player` 保存当前位置和每次成功移动前所在的房间。即使两个玩家共用一张地图，各自的路线也互不影响。

`go` 先查找出口。找到出口后，`Player.move` 把原房间压入栈中，再更新位置。`back` 取出栈顶房间作为当前位置。返回这一步不会再写入历史，否则玩家会在两个房间之间来回跳转。历史保存房间引用，因此即使没有反向出口也能返回。每次压栈和出栈的均摊时间为 O(1)，空间随尚未回退的步数增长。

我用下面这条路线说明哪些操作会改变历史。表中各条命令可以逐行输入，历史按访问顺序从左到右排列，最右边是下次返回的目的地。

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

使用 JDK 17 或更高版本，在项目根目录执行以下命令即可编译并运行游戏。

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 --release 17 -d out src/cn/edu/whut/sept/zuul/*.java
java -cp out cn.edu.whut.sept.zuul.Main
```

依次输入 `help`、`look`、`go south`、`look`、`look now`、`quit`。校门外应显示 2100 g，实验室应显示 4000 g。`look now` 应提示用法并允许继续游戏。

也可以用 Maven 运行测试并打包，再启动生成的 JAR。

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

下一阶段我会复核背包和负重草稿，验证 `take`、`drop`、`drop all` 和 `items`。我尤其关注玩家带着物品换房间、丢下物品再返回时，房间和背包里的物品及总重量是否一致。

## 工具使用说明

这次实践中，我使用了 Codex 辅助分析模板、生成和修改代码、编写与执行测试、整理文档以及提交和推送版本。三个扩充点的初稿在 12 月 3 日生成，后续日期记录各版本实际完成整理和验证的时间。个人工时和学习总结留在 PSP 记录中另行补充。
