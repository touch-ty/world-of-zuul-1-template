package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** 统一保存命令名称及处理器，供解析、帮助和执行使用。 */
public class CommandWords
{
    /** 按注册顺序保存命令处理器，帮助列表也沿用该顺序。 */
    private final Map<String, CommandHandler> handlers = new LinkedHashMap<>();

    /** 创建空的命令注册表。 */
    public CommandWords() { }

    /**
     * 将一个命令名绑定到处理方法。注册成功后，解析器和帮助列表都能识别该名称。
     * @param name 单个非空命令名称
     * @param handler 命令处理器
     * @throws IllegalArgumentException 名称为空或已注册
     */
    public void register(String name, CommandHandler handler)
    {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(handler, "handler");
        if (name.isBlank() || name.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Command must be one word");
        }
        if (handlers.putIfAbsent(name, handler) != null) {
            throw new IllegalArgumentException("Duplicate command: " + name);
        }
    }

    /**
     * 判断名称是否已注册。
     * @param word 待查询名称，可以为 null
     * @return 名称存在时返回 true
     */
    public boolean isCommand(String word) { return handlers.containsKey(word); }

    /**
     * 取得命令处理器。
     * @param word 待查询名称
     * @return 对应处理器，不存在时返回 null
     */
    public CommandHandler getHandler(String word) { return handlers.get(word); }

    /**
     * 按注册顺序输出可用命令。
     * @param output 输出目标
     */
    public void showAll(PrintStream output)
    {
        output.println(String.join("  ", handlers.keySet()));
    }
}
