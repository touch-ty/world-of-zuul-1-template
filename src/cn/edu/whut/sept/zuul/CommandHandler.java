package cn.edu.whut.sept.zuul;

/** 注册表中的命令处理接口。返回值告诉游戏循环是否应当退出。 */
@FunctionalInterface
public interface CommandHandler
{
    /**
     * 执行一个已解析命令。
     * @param command 命令及可选参数
     * @return 需要结束游戏时返回 true
     */
    boolean execute(Command command);
}
