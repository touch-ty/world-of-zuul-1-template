# World of Zuul 校园文字探险设计与测试报告

软件工程实践一 · 2026 年 12 月 15 日 · [项目仓库](https://github.com/touch-ty/world-of-zuul-1-template)

原版游戏允许玩家在五个地点间移动。走进实验室后，玩家能看到出口，却不知道房间里有什么。想沿原路返回，还得记住来时走过的每个方向。这两个场景分别对应本次扩充的 `look` 和 `back`。

原来的命令名称和处理逻辑分别维护，新增命令时容易漏改。统一注册方式后，解析器、帮助列表和游戏循环可以共用一份命令定义。当前版本保留原地图，新增六件物品，支持逐步返回，43 项 JUnit 测试全部通过。背包与负重限制列入下一次迭代。

## 原始工程结构

从校门外出发，输入 `go south` 就能到达实验室。这个过程涉及原始工程中的六个类。

1. `Main` 启动 `Game`。`Game` 创建五个房间，设置出口，把校门外设为起点。
2. `Parser` 读取一行输入，用 `CommandWords` 确认 `go` 是有效命令，再将 `go` 和 `south` 封装为 `Command`。
3. `Game.processCommand()` 判断命令名，调用移动方法。当前 `Room` 的南侧出口指向计算机实验室，游戏据此更新位置并显示房间信息。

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

原来的 `Game` 同时保存当前位置、分派命令和输出结果。支持连续返回还需要记录整条路线。如果继续把这些状态留在 `Game` 中，测试一次回退就要先创建整张校园地图。

## 当前结构与设计

`Game` 仍然负责创建地图和组织交互。命令注册与查找交给 `CommandWords`，房间内容由 `Room` 管理，位置和来路由 `Player` 管理。这样可以在不启动交互循环的情况下，直接测试移动、返回和物品查询。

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

### 命令注册与分派

原来只在 `CommandWords` 中添加命令名，会出现解析器能认出命令、`Game` 却没有对应处理分支的情况。现在，`CommandWords` 用 `LinkedHashMap<String, CommandHandler>` 把名称和处理方法保存在一起。帮助列表也按注册顺序输出。

以新增的两条命令为例，[Game 的构造方法](src/cn/edu/whut/sept/zuul/Game.java)通过方法引用完成注册。

```java
commands.register("look", this::look);
commands.register("back", this::back);
```

解析器检查名称，`Game.processCommand()` 按名称取出处理器并执行。处理方法返回 `true` 表示结束游戏，返回 `false` 表示继续读取命令。新增命令只需实现处理方法并注册，无需扩展分派逻辑。

目前的五条命令都可以直接复用 `Game` 的方法，没必要为每个命令各建一个类。若以后某条命令需要独立保存状态，也可以让单独的类实现 `CommandHandler`，沿用同一套注册方式。

### 输入错误与退出

原解析器只读取前两个单词，会把 `go south extra` 当成有效移动。现在由 `Parser` 检查命令名和单词数量，再由各个处理方法判断参数是否合适。

| 输入 | 处理结果 | 对游戏状态的影响 |
| --- | --- | --- |
| 空行、未知名称、`go south extra` | 提示无法识别命令 | 不移动，继续读取 |
| `go` | 提示 `Go where?` | 等待下一条命令 |
| `look now` 或 `back now` | 显示对应命令的用法 | 不改变位置和历史 |
| `quit now` | 提示 `Quit what?` | 继续游戏 |
| `quit` 或输入流结束 | 结束循环并输出告别语 | 正常退出 |

## 房间物品与 look

同一件物品的重量不会因为换了房间而改变。`Item` 因此只保存名称、描述和重量，`Room` 则记录哪些物品在房间里。物品创建后属性固定，描述不能为空。查看时不会改变物品的位置。

- **名称**以小写英文字母开头，后续可含小写字母、数字、下划线和连字符。`all` 是保留字。同一房间内名称唯一，重复添加时保留原物品。
- **重量**按整数克保存，可以为零，不能为负数。总重量用 `long` 累加，两个重量均为 `Integer.MAX_VALUE` 的物品相加时仍能得到正确结果。
- **物品列表**由 `Room.getItems()` 以只读快照的形式返回。调用方不能通过列表修改房间，之后增删物品也不会改变已经取得的快照。

| 地点 | 初始物品 | 房间总重量 |
| --- | --- | ---: |
| 校门外 | 铜钥匙 `key`（100 g）、校园指南 `book`（2000 g） | 2100 g |
| 阶梯教室 | 粉笔 `chalk` | 200 g |
| 校园酒吧 | 陶瓷杯 `mug` | 500 g |
| 计算机实验室 | 笔记本电脑 `laptop` | 4000 g |
| 管理办公室 | 打印机 `printer` | 9000 g |

进入游戏、移动成功、返回和 `look` 都调用 `describeRoom()`。例如，从校门外进入实验室后再次查看，应当只看到笔记本电脑，不能残留起点的钥匙和指南。下面是实际运行时的输出。

```text
> You are in a computing lab.
Exits: north east
Room items:
  laptop (4000 g): a laptop for programming
Room total: 4000 g
```

## 连续返回与移动历史

从校门外向南走，或从办公室向西走，都能进入实验室。两条路线的终点相同，执行 `back` 时却要回到不同的地方。只保存上一间房又只能退一步。因此，`Player` 用一个 `ArrayDeque<Room>` 按栈的方式保存经过的房间。

`move` 先检查出口，存在时才将离开的房间压栈并更新位置。`back` 直接取出栈顶的房间，不要求地图上存在反向出口，也不会把这次返回重新压栈。每次压栈和出栈的均摊时间为 O(1)，保留的房间引用数量等于还可以返回的步数。

下面这条路线穿插了无效方向、多余参数和房间查看。历史一栏按访问顺序排列，最右边是下一次返回的目的地。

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

回到校门外不一定表示历史已空。例如，从起点先执行 `go south`，再执行 `go north`，玩家虽然回到了校门外，历史中仍有两步。这时执行 `back` 应回到实验室。[PlayerTest](test/cn/edu/whut/sept/zuul/PlayerTest.java) 同时验证了绕回起点、经过单向出口和回退后改走岔路的情况。

## 验证方法与结果

运行环境为 Windows、JDK 24.0.2、Maven 3.9.9，编译目标为 Java 17。项目根目录下执行以下命令可运行测试、生成覆盖率报告并启动游戏。

```shell
mvn -B -ntp clean verify
java -jar target/world-of-zuul-1.0.0.jar
```

[README](README.md) 提供了直接使用 JDK 编译的方法和试玩路线。运行游戏后可以逐行输入上表中的命令，核对每次移动的结果。交互测试把命令序列传给 `Scanner`，再用 `PrintStream` 收集输出，按顺序检查提示、位置和物品。

| 测试类 | 用例数 | 验证内容 |
| --- | --- | --- |
| CommandTest | 2 | 命令值对象 |
| ParserTest | 6 | 分词、输入结束和注册表扩展 |
| GameTest | 9 | 移动、帮助、退出、无效输入、连续返回和房间展示 |
| PlayerTest | 7 | 单向出口、岔路、重复经过起点、移动失败、历史隔离与初始状态 |
| ItemTest | 7 | 名称、描述、重量边界 |
| RoomTest | 7 | 出口、多个物品、重名保护、快照及重量溢出 |
| LookTest | 5 | 当前房间、连续查看、多余参数及帮助列表 |

12 月 15 日，43 项测试全部通过，无失败、错误或跳过。Javadoc 通过 `-Werror` 检查，打包后的 JAR 也走完了上述返回路线。

JaCoCo 记录的行覆盖率为 98.21%（165/168），分支覆盖率为 100%（60/60）。未覆盖的三行位于 `Main.main` 和 `Game` 无参构造方法。JUnit 使用可传入输入输出的构造方法，单独启动 JAR 的过程未计入这份报告。

本次在纯英文路径下生成了 `target/site/jacoco/index.html`。此前在 Windows 中文路径下未获得预期的数据文件，换目录只能暂时绕开问题。各版本的验证过程和差异见[开发记录](docs/DEVELOPMENT.md)。

## 后续工作

下一次迭代计划加入背包、拾取、丢弃和负重限制。验收时将同时核对物品的位置和两个容器的总重量。例如，在校门外拾取 100 g 的钥匙后，房间总重应从 2100 g 降至 2000 g，背包应增加 100 g。若在实验室丢下钥匙后返回校门外，钥匙应留在实验室。超重、重名等失败情形的验收条件见[开发计划](docs/PLAN.md)。
