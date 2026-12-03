package cn.edu.whut.sept.zuul;

/** 可注册的命令行为，通过方法引用连接具体实现。 */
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
