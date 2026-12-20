# World of Zuul · 校园文字探险

World of Zuul 是一款用 Java 17 编写的命令行文字探险游戏。玩家从校门外出发，在五个地点之间自由探索。每次进入房间，终端都会列出出口、物品描述和重量。

起点放着一把铜钥匙和一本校园指南。用 `take key` 拿起钥匙，向南走进实验室，再用 `drop key` 放下它。沿原路返回时，钥匙会留在实验室。输入 `items` 可以随时查看房间和背包里的物品。

[设计与测试报告](REPORT.md) · [开发记录](docs/DEVELOPMENT.md) · [开发计划](docs/PLAN.md) · [课程任务](docs/ASSIGNMENT.md)

## 启动游戏

需要 JDK 17 或更高版本。仓库自带 Maven Wrapper，首次运行时会下载 Maven 3.9.9 和项目依赖。在项目根目录执行以下命令。

**Windows PowerShell**

```powershell
.\mvnw.cmd -B -ntp clean verify
java -jar target/world-of-zuul-1.0.0.jar
```

**Linux / macOS**

```shell
./mvnw -B -ntp clean verify
java -jar target/world-of-zuul-1.0.0.jar
```

如果已经安装 Maven，也可以用 `mvn -B -ntp clean verify` 构建。

<details>
<summary>只安装了 JDK 时，直接编译运行</summary>

在项目根目录执行以下两条命令。编译结果保存在 `out` 目录。

```shell
javac -encoding UTF-8 --release 17 -d out -sourcepath src src/cn/edu/whut/sept/zuul/Main.java
java -cp out cn.edu.whut.sept.zuul.Main
```

</details>

## 第一次探索

看到 `>` 后逐行输入命令。先带上校园指南，再去办公室试着拿起打印机。

```text
take book
items
go south
go east
take printer
items
back
back
items
quit
```

指南重 2000 g，背包只剩 8000 g 的容量。打印机重 9000 g，所以 `take printer` 会提示超重。紧接着输入 `items`，可以看到打印机仍在办公室。两次返回后，校门外只剩 100 g 的铜钥匙，指南还在背包里。

想把打印机带走，可以重新开始游戏，试试下面的路线。先拿起钥匙和指南，到办公室后用 `drop all` 腾出背包，再拿打印机。

```text
take key
take book
go south
go east
take printer
drop all
items
take printer
items
quit
```

第一次拿打印机会超重。放下钥匙和指南后，办公室里的物品共重 11100 g，背包为空。再次拾取时，打印机进入背包，房间里留下 2100 g 的钥匙和指南。10000 g 的上限只限制背包。

## 命令与地图

| 命令 | 用法 |
| --- | --- |
| `help` | 显示游戏提示和当前可用的命令。 |
| `go <方向>` | 按指定方向移动，例如 `go south`。可用方向见当前房间的 `Exits` 一行。 |
| `look` | 再次查看位置、出口、每件物品和总重量。 |
| `back` | 回到上次成功移动前的位置。可以连续使用，走错方向不会改变返回路线。 |
| `take <物品名>` | 拾取当前房间的物品，例如 `take key`。超重或背包中已有同名物品时，物品留在原处。 |
| `drop <物品名>` | 把一件随身物品放在当前房间，例如 `drop key`。 |
| `drop all` | 放下全部随身物品。如果有一件与房间物品重名，整次操作取消。 |
| `items` | 分别列出房间和背包里的物品及总重量，显示背包负重上限。 |
| `quit` | 结束游戏。 |

地图上方为北。方向用小写英文输入，分别是 `north`（北）、`south`（南）、`east`（东）和 `west`（西）。

```text
Campus pub ─── Main entrance ─── Lecture theater
                     │
               Computing lab ─── Admin office
```

从校门外输入 `go west` 可以进入校园酒吧。在没有西侧出口的实验室输入同一条命令，游戏会提示 `There is no door!`，当前位置保持不变。

## 开发与测试

- [游戏入口](src/cn/edu/whut/sept/zuul/Main.java)启动命令循环。[Game](src/cn/edu/whut/sept/zuul/Game.java) 注册命令，[Room](src/cn/edu/whut/sept/zuul/Room.java) 管理出口和物品，[Player](src/cn/edu/whut/sept/zuul/Player.java) 保存位置、移动历史和背包。
- 只运行[单元测试和交互测试](test/cn/edu/whut/sept/zuul)时，把构建命令中的 `clean verify` 换成 `test`。完整构建后，用浏览器打开 `target/site/jacoco/index.html` 查看行和分支覆盖率。
- [GitHub Actions](https://github.com/touch-ty/world-of-zuul-1-template/actions/workflows/build.yml) 在 Windows 和 Ubuntu 上执行构建，检查覆盖率文件和 Javadoc，再把[示例命令](examples/demo-input.txt)输入打包后的游戏。每次运行的 Artifacts 中可下载测试报告、覆盖率报告和游戏输出。
- [12 月 20 日验收](https://github.com/touch-ty/world-of-zuul-1-template/actions/runs/50566890761)中，Windows 和 Ubuntu 各通过 67 项测试。两端的行覆盖率均为 98.77%，分支覆盖率均为 99.03%。[测试报告](REPORT.md#验证方法与结果)列出了各组测试的结果和四条试玩路线。

要在本地重放示例，先完成打包，再执行以下命令。游戏会先提示打印机超重。回到校门外后，先放下钥匙，再放下背包里的其余物品。此时房间总重为 6100 g，背包为空。

```powershell
# Windows PowerShell
Get-Content examples/demo-input.txt | java -jar target/world-of-zuul-1.0.0.jar
```

```shell
# Linux / macOS
java -jar target/world-of-zuul-1.0.0.jar < examples/demo-input.txt
```

项目基于 [World of Zuul 课程模板](https://github.com/wutaise/world-of-zuul-1-template) 扩展，保留了原有五个地点及其出口。
