package cn.edu.whut.sept.zuul;

/** 保存命令名称和至多一个参数，不负责执行。 */
public class Command
{
    /** 解析出的命令名。 */
    private final String commandWord;
    /** 命令的可选参数，例如方向或物品名称。 */
    private final String secondWord;

    /**
     * 创建命令值对象。
     * @param firstWord 命令名称，null 表示未知命令
     * @param secondWord 可选参数，null 表示无参数
     */
    public Command(String firstWord, String secondWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }

    /** @return 命令名称，未知命令返回 null */
    public String getCommandWord() { return commandWord; }

    /** @return 可选参数，没有参数返回 null */
    public String getSecondWord() { return secondWord; }

    /** @return 命令名称是否无法识别 */
    public boolean isUnknown() { return commandWord == null; }

    /** @return 是否包含参数 */
    public boolean hasSecondWord() { return secondWord != null; }
}
