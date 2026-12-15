package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Scanner;

/**
 * 创建校园地图和玩家，注册命令并运行交互循环。
 * 基于 Michael Kölling 和 David J. Barnes 的 World of Zuul 示例扩充。
 */
public class Game
{
    private final CommandWords commands = new CommandWords();
    private final Parser parser;
    private final PrintStream output;
    private final Player player;

    /** 创建使用标准输入输出的游戏。 */
    public Game() { this(new Scanner(System.in), System.out); }

    /**
     * 使用指定的输入和输出运行游戏，便于重放一段命令并核对输出。
     * @param input 用户输入，由调用方管理生命周期
     * @param output 游戏输出
     */
    public Game(Scanner input, PrintStream output)
    {
        this.output = output;
        player = new Player("Explorer", createRooms());
        commands.register("go", this::goRoom);
        commands.register("help", this::printHelp);
        commands.register("quit", this::quit);
        commands.register("look", this::look);
        commands.register("back", this::back);
        parser = new Parser(commands, input, output);
    }

    /** @return 创建原有五个房间、出口及初始物品后的起点 */
    private Room createRooms()
    {
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);
        outside.addItem(new Item("key", "a small brass key", 100));
        outside.addItem(new Item("book", "a guide to the university", 2000));
        theater.addItem(new Item("chalk", "a box of white chalk", 200));
        pub.addItem(new Item("mug", "an empty ceramic mug", 500));
        lab.addItem(new Item("laptop", "a laptop for programming", 4000));
        office.addItem(new Item("printer", "a heavy office printer", 9000));
        return outside;
    }

    /** 运行主循环，直到 quit 或输入流结束。 */
    public void play()
    {
        output.println("Welcome to the World of Zuul!");
        output.println("Type 'help' if you need help.");
        describeRoom();
        Command command;
        while ((command = parser.getCommand()) != null) {
            if (processCommand(command)) { break; }
        }
        output.println("Thank you for playing. Good bye.");
    }

    /**
     * 根据命令名查找处理方法。无法识别的命令只显示提示，游戏继续等待输入。
     * @param command 待执行命令
     * @return 需要退出时返回 true
     */
    public boolean processCommand(Command command)
    {
        CommandHandler handler = commands.getHandler(command.getCommandWord());
        if (handler == null) {
            output.println("I don't know what you mean...");
            return false;
        }
        return handler.execute(command);
    }

    /**
     * 输出帮助与可用命令。
     * @param command help 命令
     * @return false，继续游戏
     */
    private boolean printHelp(Command command)
    {
        output.println("Explore the university. Use go <direction> to move.");
        output.println("Use look to inspect the room and its items.");
        output.println("Use back to return one step. Repeat to retrace your route.");
        output.println("Your command words are:");
        commands.showAll(output);
        return false;
    }

    /**
     * 尝试沿指定方向移动。方向缺失或没有对应出口时，位置和移动历史均不变。
     * @param command 包含方向的 go 命令
     * @return false，继续游戏
     */
    private boolean goRoom(Command command)
    {
        if (!command.hasSecondWord()) {
            output.println("Go where?");
            return false;
        }
        if (!player.move(command.getSecondWord())) {
            output.println("There is no door!");
        } else {
            describeRoom();
        }
        return false;
    }

    /** 首次进入、移动、返回和查看时显示同一份房间信息。 */
    private void describeRoom()
    {
        output.println(player.getCurrentRoom().getLongDescription());
    }

    /**
     * 查看当前位置和房间物品。
     * @param command 无参数 look 命令
     * @return false，继续游戏
     */
    private boolean look(Command command)
    {
        if (!rejectArgument(command)) {
            describeRoom();
        }
        return false;
    }

    /**
     * 沿来路返回一步，历史为空时提示玩家并留在原地。
     * @param command 无参数 back 命令
     * @return false，继续游戏
     */
    private boolean back(Command command)
    {
        if (rejectArgument(command)) { return false; }
        if (player.back()) {
            describeRoom();
        } else {
            output.println("There is no previous room.");
        }
        return false;
    }

    /**
     * 检查只接受命令名的输入，发现多余参数时打印用法。
     * @param command 待检查命令
     * @return 有多余参数时输出提示并返回 true
     */
    private boolean rejectArgument(Command command)
    {
        if (command.hasSecondWord()) {
            output.println("Usage: " + command.getCommandWord());
            return true;
        }
        return false;
    }

    /**
     * 只接受无参数退出命令。
     * @param command quit 命令
     * @return 无参数时返回 true
     */
    private boolean quit(Command command)
    {
        if (command.hasSecondWord()) {
            output.println("Quit what?");
            return false;
        }
        return true;
    }
}
