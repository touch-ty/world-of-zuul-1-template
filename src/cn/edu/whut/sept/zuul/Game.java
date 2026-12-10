package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Scanner;

/**
 * 初始化校园地图，通过命令注册表运行文字探险游戏。
 * 基于 Michael Kölling 和 David J. Barnes 的 World of Zuul 示例扩充。
 */
public class Game
{
    private final CommandWords commands = new CommandWords();
    private final Parser parser;
    private final PrintStream output;
    private Room currentRoom;

    /** 创建使用标准输入输出的游戏。 */
    public Game() { this(new Scanner(System.in), System.out); }

    /**
     * 创建可使用脚本输入进行测试的游戏。
     * @param input 用户输入，由调用方管理生命周期
     * @param output 游戏输出
     */
    public Game(Scanner input, PrintStream output)
    {
        this.output = output;
        createRooms();
        commands.register("go", this::goRoom);
        commands.register("help", this::printHelp);
        commands.register("quit", this::quit);
        commands.register("look", this::look);
        parser = new Parser(commands, input, output);
    }

    /** 创建原有的五个房间，保持出口关系。 */
    private void createRooms()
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
        currentRoom = outside;
    }

    /** 运行主循环，直到 quit 或输入流结束。 */
    public void play()
    {
        output.println("Welcome to the World of Zuul!");
        output.println("Type 'help' if you need help.");
        output.println(currentRoom.getLongDescription());
        Command command;
        while ((command = parser.getCommand()) != null) {
            if (processCommand(command)) { break; }
        }
        output.println("Thank you for playing. Good bye.");
    }

    /**
     * 通过注册表执行命令，无需增加 if 分支。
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
        output.println("Your command words are:");
        commands.showAll(output);
        return false;
    }

    /**
     * 经指定出口移动，失败时保持当前位置。
     * @param command 包含方向的 go 命令
     * @return false，继续游戏
     */
    private boolean goRoom(Command command)
    {
        if (!command.hasSecondWord()) {
            output.println("Go where?");
            return false;
        }
        Room nextRoom = currentRoom.getExit(command.getSecondWord());
        if (nextRoom == null) {
            output.println("There is no door!");
        } else {
            currentRoom = nextRoom;
            output.println(currentRoom.getLongDescription());
        }
        return false;
    }

    /**
     * 查看当前位置、出口、物品和总重量，拒绝多余参数。
     * @param command 无参数 look 命令
     * @return false，继续游戏
     */
    private boolean look(Command command)
    {
        if (command.hasSecondWord()) {
            output.println("Usage: look");
        } else {
            output.println(currentRoom.getLongDescription());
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
