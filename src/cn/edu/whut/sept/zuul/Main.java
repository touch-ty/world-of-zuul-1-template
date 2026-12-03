package cn.edu.whut.sept.zuul;

/** 命令行程序入口。 */
public final class Main
{
    private Main() { }

    /**
     * 启动游戏。
     * @param args 命令行参数，当前不使用
     */
    public static void main(String[] args)
    {
        new Game().play();
    }
}
