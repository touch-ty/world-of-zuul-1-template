# World of Zuul 校园文字探险设计与测试报告

软件工程实践一 · 2026 年 12 月 19 日 · [项目仓库](https://github.com/touch-ty/world-of-zuul-1-template)

## 项目目标

原版游戏允许玩家在五个地点间移动。走进实验室后，玩家能看到出口，却不知道房间里有什么。想沿原路返回，还得记住来时走过的每个方向。这两个场景分别对应本次扩充的 `look` 和 `back`。

第三项扩充是有负重上限的背包。玩家可以用 `take` 拿起物品，用 `drop` 在另一间房里放下，再用 `items` 核对两份清单。三项功能有一条共同的验收路线：从校门外带走钥匙，在实验室放下，返回校门外，再去实验室查看。此时钥匙应留在实验室，背包为空。沿原路返回只改变位置，不撤销已经发生的物品转移。

为了在保留原有地图和命令的基础上加入这些操作，我先把命令分派从条件分支改为按名称查表，再把移动历史和背包交给玩家对象管理。下文分别说明结构变化、各项操作的约束和测试结果。

## 原始工程结构

从校门外出发，输入 `go south` 就能到达实验室。这个过程涉及[原始版本](https://github.com/touch-ty/world-of-zuul-1-template/tree/9c688399fe804257567817fe9840b65fcbd81d23/src/cn/edu/whut/sept/zuul)中的六个类。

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

`Game` 负责创建地图和组织交互。现在，解析与执行共用一份命令表，玩家的移动和物品转移可以脱离交互循环单独测试。下面两张类图以 `Game` 为连接点，分别展示命令如何执行、游戏状态如何保存。

### 命令注册与分派

```mermaid
classDiagram
    Main ..> Game : 启动
    Game --> Parser : 输入解析
    Game --> CommandWords : 注册和分派
    Game ..> Command : 接收
    Game ..> CommandHandler : 调用
    Parser --> CommandWords : 校验名称
    Parser ..> Command : 生成
    CommandWords --> CommandHandler : 保存处理器
    CommandHandler ..> Command : 执行参数
    class Game {
        +play() void
        +processCommand(Command) boolean
    }
    class Parser {
        +getCommand() Command
        +parse(String) Command
    }
    class CommandWords {
        +register(String, CommandHandler) void
        +isCommand(String) boolean
        +getHandler(String) CommandHandler
        +showAll(PrintStream) void
    }
    class CommandHandler {
        <<interface>>
        +execute(Command) boolean
    }
```

原来的 `CommandWords` 只保存合法的名称。新增命令时如果忘了修改 `Game.processCommand()`，解析器仍能识别它，游戏却没有对应的动作。现在，`CommandWords` 用 `LinkedHashMap<String, CommandHandler>` 把名称和处理方法保存在一起，帮助列表按注册顺序输出。`register` 用 `putIfAbsent` 检查重名，重复注册会抛出异常，原有处理方法仍然有效。

例如，[Game 的构造方法](src/cn/edu/whut/sept/zuul/Game.java)通过方法引用注册拾取和查询命令：

```java
commands.register("take", this::take);
commands.register("items", this::items);
```

解析器检查名称，`Game.processCommand()` 按名称取出处理器并执行。处理方法返回 `true` 表示结束游戏，返回 `false` 表示继续读取命令。八条命令共用这段分派逻辑，`drop all` 中的 `all` 作为参数传给 `drop`。

[ParserTest](test/cn/edu/whut/sept/zuul/ParserTest.java) 先创建解析器，再临时注册 `dance`。原解析器能够识别这个新名称，命令列表会显示它，取出的处理器也能执行。测试同时检查了重复注册、空名称和含空格的名称。这些检查让命令表的配置错误在注册时就能暴露。

### 玩家、房间与物品

`Game` 创建地图时把起点传给 `Player`。每个玩家有自己的当前位置、移动历史和背包。多个玩家可以引用同一个房间，因此从房间取走物品后，其他玩家再查看这个房间时也看不到它。

```mermaid
classDiagram
    Game --> Player : player
    Game ..> Room : 创建地图
    Game ..> Item : 放置初始物品
    Game ..> TakeResult : 选择提示
    Player ..> TakeResult : 拾取结果
    Player --> "1" Room : currentRoom
    Player --> "0..*" Room : history
    Player "0..1" o-- "0..*" Item : inventory
    class Player {
        -String name
        -int maxWeight
        +getCurrentRoom() Room
        +move(String) boolean
        +back() boolean
        +take(String) TakeResult
        +drop(String) boolean
        +dropAll() boolean
        +getItems() List
        +getCurrentWeight() int
        +getMaxWeight() int
    }
    Room --> Room : exits
    Room "0..1" o-- "0..*" Item : items
    class TakeResult {
        <<enumeration>>
        TAKEN
        NOT_FOUND
        TOO_HEAVY
        DUPLICATE
    }
    class Item {
        -String name
        -String description
        -int weight
        +getDisplayString() String
    }
    class Room {
        +addItem(Item) boolean
        +getItem(String) Item
        +removeItem(String) Item
        +getItems() List
        +getTotalWeight() long
        +getLongDescription() String
    }
```

图中的 `TakeResult` 是 [Player](src/cn/edu/whut/sept/zuul/Player.java) 的内部枚举。拾取成功、房间内找不到物品、超重和背包内重名分别对应四种结果。`Player.take()` 只判断能否转移物品，`Game` 负责把结果转换为提示。这样，单元测试可以直接断言失败原因，交互测试再检查玩家看到的文字。

### 输入错误与退出

原解析器只读取前两个单词，会把 `go south extra` 当成有效移动。现在由 `Parser` 检查命令名和单词数量，再由各个处理方法判断参数是否合适。

| 输入 | 处理结果 | 对游戏状态的影响 |
| --- | --- | --- |
| 空行、未知名称、`go south extra` | 提示无法识别命令 | 不移动，继续读取 |
| `go` | 提示 `Go where?` | 等待下一条命令 |
| `look now`、`back now`、`items now` 或 `help now` | 显示对应命令的用法 | 不改变位置、历史和物品 |
| `take` | 提示 `Take what?` | 不改变房间和背包 |
| `drop` | 提示 `Drop what?` | 等待输入物品名或 `all` 的完整命令 |
| 空背包执行 `drop all` | 提示 `Your backpack is empty.` | 房间和背包保持原样 |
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

## 物品拾取与负重限制

玩家在校门外拾取钥匙后，即使走进实验室再返回，钥匙也应留在背包里。因此，移动历史只保存所经过的房间。背包由 `Player` 单独管理，按拾取顺序列出物品。`items` 先打印当前房间的物品和总重，再打印背包的物品、总重和负重上限。

`Player.take` 先在当前房间查找物品，再检查背包是否已有同名物品、剩余容量是否足够。只有三项检查都通过，才把同一个 `Item` 实例移入背包。失败时返回具体原因，由 `Game` 显示提示。

背包默认上限为 10000 g。用“物品重量大于剩余容量”判断超重，可以避免两个大整数相加溢出。背包总重从现有物品计算，查询需要遍历背包，但省去了每次转移时同步维护重量计数的步骤。

| 场景 | 验证结果 |
| --- | --- |
| 持有 2000 g 的指南，再拾取 9000 g 的打印机 | 游戏提示超重，打印机留在办公室，背包仍为 2000 g |
| 恰好装满 10000 g 后再拾取物品 | 拒绝 1 g 的物品，允许 0 g 的物品 |
| 背包已有 100 g 的钥匙，另一个房间也有名为 `key` 的 200 g 物品 | 拒绝拾取，两件物品的位置、实例和重量都不变 |
| 两名玩家共用起点，第一人取走钥匙后离开再返回 | 第二人无法再次拾取，钥匙只在第一人的背包里 |

## 放下单件和全部物品

`drop key` 先在背包里查找钥匙，再调用 `Room.addItem`。房间接收成功后，`Player` 才从背包中移除钥匙。这样可以保留物品原有的描述和重量，也不会覆盖房间中的同名物品。

如果把 `drop all` 实现为逐件调用 `drop`，最后一件重名时，前面的物品已经离开背包。为避免这种情况，`dropAll()` 先检查所有名称。只要发现一个冲突就直接返回；全部通过后，再按拾取顺序把物品加入房间并清空背包。

[PlayerTest](test/cn/edu/whut/sept/zuul/PlayerTest.java) 用两把同名但重量不同的钥匙验证这一点。玩家先拿 2000 g 的指南，再拿 100 g 的钥匙。实验室里已有一把 200 g 的钥匙。执行批量放下后，指南和钥匙仍按原顺序留在背包里，总重 2100 g；实验室仍只有原来的 200 g 钥匙。回到没有冲突的起点重试，两件物品都能放下。

## 验证方法与结果

项目的编译目标为 Java 17。本地分别在 Windows 的 JDK 17.0.14 和 24.0.2 下验证，使用 Maven Wrapper 固定 Maven 3.9.9。在项目根目录运行以下命令可执行测试、生成覆盖率报告并启动游戏。Linux 和 macOS 下将首行的 `.\mvnw.cmd` 换成 `./mvnw`。

```powershell
.\mvnw.cmd -B -ntp clean verify
java -jar target/world-of-zuul-1.0.0.jar
```

[README](README.md#第一次探索) 提供了直接使用 JDK 编译的方法和两条试玩路线。单元测试直接检查玩家的位置、物品实例和清单顺序。交互测试把命令序列传给 `Scanner`，再用 `PrintStream` 收集输出，按顺序检查提示、位置和物品。

| 测试类 | 用例数 | 验证内容 |
| --- | --- | --- |
| CommandTest | 2 | 命令值对象 |
| ParserTest | 6 | 分词、输入结束和注册表扩展 |
| GameTest | 18 | 命令输入、连续返回、跨房间放下物品、清空背包后重新拾取和空背包提示 |
| PlayerTest | 20 | 移动历史、背包隔离、物品转移、负重边界、重名保护与批量操作失败后重试 |
| ItemTest | 7 | 名称、描述、重量边界 |
| RoomTest | 7 | 出口、多个物品、重名保护、快照及重量溢出 |
| LookTest | 5 | 当前房间、连续查看、多余参数及帮助列表 |

12 月 19 日从个人仓库下载 [`df90c32` 的源码](https://github.com/touch-ty/world-of-zuul-1-template/tree/df90c32c0c8756e798af653077c66b7a622dbc71)，在新的“校园探险”目录中构建。7 个测试类共运行 65 项测试，全部通过，无失败、错误或跳过。用 Maven 打包后运行 JAR，再用 `javac --release 17` 直接编译运行，两种启动方式在以下三组输入下的输出逐行一致。

| 输入 | 核对结果 |
| --- | --- |
| 只带指南去办公室，尝试拿打印机，再连续返回两次 | 超重后打印机仍在办公室。回到校门外时，房间里只有 100 g 的钥匙，背包里仍有 2000 g 的指南。 |
| 带钥匙和指南去办公室，放下全部物品后重试 | 放下后房间总重 11100 g，背包为空。再拾取后房间剩 2100 g，背包中的打印机重 9000 g，两边总重不变。 |
| 重放 [19 条示例命令](examples/demo-input.txt) | 历史用完时提示无法返回。放下全部物品后校门外共有 6100 g，背包为空。`quit now` 被拒绝，随后 `quit` 正常退出。 |

JaCoCo 记录的行覆盖率为 97.93%（237/242），分支覆盖率为 97.09%（100/103）。`Player` 的 51 行和 28 个分支均已覆盖。未执行的 5 行分别位于 `Main.main`、`Game` 的无参构造方法和两处重名提示。交互测试使用带输入输出参数的构造方法，单独启动 JAR 的过程未计入覆盖率。

### 代码注释与接口约定

[包说明](src/cn/edu/whut/sept/zuul/package-info.java)概括命令表、地图和玩家之间的关系。方法注释重点说明调用方容易混淆的行为。例如，`Parser.getCommand()` 在输入结束时返回 `null`，空行则返回无效命令；`Player.dropAll()` 对空背包返回 `true`，而交互层会提前判断并提示背包为空。负重检查和批量放下的行内注释说明了为什么先做减法、为什么要分两次遍历。使用 JDK 17 的 `javadoc -private -Werror` 生成文档，包含私有成员的检查通过。

### 中文路径下的覆盖率报告

12 月 18 日，在 Windows 的中文目录中用修改前的配置构建，65 项测试都通过了，但 JaCoCo 报告步骤提示找不到执行数据。检查目录后发现，数据写入了名称乱码的相邻目录。仅看 Maven 的 `BUILD SUCCESS` 无法发现这个问题。

先把代理和输出位置都改为相对路径后，两套本地 JDK 均能生成报告，但 GitHub 的 Windows 运行器在加载项目内的代理时退出了。调整后的[构建配置](pom.xml)把 JaCoCo 代理声明为测试依赖，交给 Maven 解析它在本地依赖仓库中的位置。Surefire 加载该代理，执行数据则写到相对路径 `target/jacoco.exec`。重新构建后，两个本地环境均生成了 HTML 和 XML 报告，覆盖率与 12 月 17 日在英文路径下的结果一致。

### 持续集成与回归结果

[12 月 18 日的 GitHub Actions 构建](https://github.com/touch-ty/world-of-zuul-1-template/actions/runs/50206325946)在 Windows 和 Ubuntu 上分别用 JDK 17 构建项目。两个任务都将源码检出到“校园探险”目录，检查测试结果、覆盖率文件和包含私有成员的 Javadoc，再运行打包后的游戏。检查覆盖率时，除了确认 HTML 和 XML 报告存在，还要确认 XML 中有实际覆盖的代码行。

| 环境 | 测试通过 | 失败 / 错误 / 跳过 | 行覆盖 | 分支覆盖 | Javadoc 与 JAR 试玩 |
| --- | ---: | ---: | ---: | ---: | --- |
| Windows | 65 | 0 / 0 / 0 | 237/242 | 100/103 | 通过 |
| Ubuntu | 65 | 0 / 0 / 0 | 237/242 | 100/103 | 通过 |

两个平台运行同一套用例，覆盖行数、分支数和示例命令的最终结果与 12 月 19 日的本地验证一致。

## 迭代复盘与改进方向

[开发计划](docs/PLAN.md)把连续返回安排在 12 月 14 日前完成，实际在 15 日通过验收。随后把背包拆成拾取与查询、单件与批量放下两次提交。16 日先确认超重时物品留在原地，17 日再用同一台打印机验证清空背包后可以重试。各版本的提交和测试结果见[开发记录](docs/DEVELOPMENT.md)。

这次最容易误判的是超重测试。进入办公室时，游戏已经显示过打印机。如果在整段输出中查找 `printer`，即使拾取失败后打印机消失了，测试仍可能通过。我把检查范围缩到超重提示之后的 `items` 输出，同时核对房间和背包的重量。批量放下也采用了相同的思路：让最后一件物品发生冲突，再检查前面的物品是否被错误转移。

目前五个地点的物品名称各不相同。重名拾取和批量放下失败已用自建房间验证，游戏中的两条对应提示尚未通过交互测试。后续可以让 `Game` 接受测试指定的起始房间，在两个房间各放一把钥匙，重放拾取和放下命令，同时核对提示、物品归属和顺序。这样能覆盖从输入到输出的完整过程，也不必为测试改动正式地图。
