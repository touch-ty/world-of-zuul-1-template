package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Scanner;

/** 从输入流读取一行，解析一个命令和至多一个参数。 */
public class Parser
{
    private final CommandWords commands;
    private final Scanner reader;
    private final PrintStream output;

    /**
     * 注入命令注册表和输入输出，便于独立测试。
     * @param commands 游戏使用的同一命令注册表
     * @param reader 由调用方管理生命周期的输入流
     * @param output 提示符输出目标
     */
    public Parser(CommandWords commands, Scanner reader, PrintStream output)
    {
        this.commands = commands;
        this.reader = reader;
        this.output = output;
    }

    /**
     * 读取下一条命令，输入结束时正常停止读取。
     * @return 解析的命令，输入流结束时返回 null
     */
    public Command getCommand()
    {
        output.print("> ");
        return reader.hasNextLine() ? parse(reader.nextLine()) : null;
    }

    /**
     * 解析一行，拒绝空输入、未知名称和多余参数。
     * @param line 待解析文本
     * @return 命令对象，无效输入的命令名称为 null
     */
    public Command parse(String line)
    {
        String trimmed = line.trim();
        if (trimmed.isEmpty()) {
            return new Command(null, null);
        }
        String[] words = trimmed.split("\\s+");
        if (words.length > 2 || !commands.isCommand(words[0])) {
            return new Command(null, null);
        }
        return new Command(words[0], words.length == 2 ? words[1] : null);
    }
}
