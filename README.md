# World of Zuul · 校园文字探险

World of Zuul 是一款用 Java 17 编写的命令行文字探险游戏。玩家从校门外出发，在五个地点之间自由探索。每次进入房间，终端都会列出出口、物品描述和重量。

起点放着一把铜钥匙和一本校园指南。向东是阶梯教室，向西是校园酒吧，向南则通往计算机实验室。途中可以用 `look` 再看一眼周围的物品，也可以连续输入 `back` 沿原路返回。

[设计与测试报告](REPORT.md) · [开发记录](docs/DEVELOPMENT.md) · [开发计划](docs/PLAN.md) · [课程任务](docs/ASSIGNMENT.md)

## 启动游戏

需要 JDK 17 或更高版本。已安装 Maven 时，在项目根目录运行测试并打包，然后启动游戏。

```shell
mvn -B -ntp clean verify
java -jar target/world-of-zuul-1.0.0.jar
```

<details>
<summary>只安装了 JDK 时，直接编译运行</summary>

在项目根目录执行以下两条命令。编译结果保存在 `out` 目录。

```shell
javac -encoding UTF-8 --release 17 -d out -sourcepath src src/cn/edu/whut/sept/zuul/Main.java
java -cp out cn.edu.whut.sept.zuul.Main
```

</details>

## 第一次探索

看到 `>` 后逐行输入命令。试着找到校园里最重的物品，再回到起点。

```text
look
go south
go east
look
back
back
quit
```

校门外两件物品合计 2100 g，实验室的笔记本电脑重 4000 g，办公室的打印机重 9000 g。第一次返回时应重新看到笔记本电脑，第二次返回时应看到钥匙和指南。

## 命令与地图

| 命令 | 用法 |
| --- | --- |
| `help` | 显示游戏提示和当前可用的命令。 |
| `go <方向>` | 按指定方向移动，例如 `go south`。可用方向见当前房间的 `Exits` 一行。 |
| `look` | 再次查看位置、出口、每件物品和总重量。 |
| `back` | 回到上次成功移动前的位置。可以连续使用，走错方向不会改变返回路线。 |
| `quit` | 结束游戏。 |

地图上方为北。方向用小写英文输入，分别是 `north`（北）、`south`（南）、`east`（东）和 `west`（西）。

```text
Campus pub ─── Main entrance ─── Lecture theater
                     │
               Computing lab ─── Admin office
```

从校门外输入 `go west` 可以进入校园酒吧。在没有西侧出口的实验室输入同一条命令，游戏会提示 `There is no door!`，当前位置保持不变。

## 开发与测试

- [游戏入口](src/cn/edu/whut/sept/zuul/Main.java)启动命令循环。[Game](src/cn/edu/whut/sept/zuul/Game.java) 注册命令，[Room](src/cn/edu/whut/sept/zuul/Room.java) 管理出口和物品，[Player](src/cn/edu/whut/sept/zuul/Player.java) 保存位置和移动历史。
- 运行 `mvn test` 执行[单元测试和交互测试](test/cn/edu/whut/sept/zuul)。执行 `mvn clean verify` 后可在 `target/site/jacoco/index.html` 查看覆盖率。Windows 中文路径下若未生成报告，参见[构建与覆盖率](docs/DEVELOPMENT.md#构建与覆盖率)。
- [下一次迭代](docs/PLAN.md)计划加入背包，支持拾取和丢弃物品，并限制携带物品的总重量。

项目基于 [World of Zuul 课程模板](https://github.com/wutaise/world-of-zuul-1-template) 扩展，保留了原有五个地点及其出口。
