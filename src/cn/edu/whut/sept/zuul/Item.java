package cn.edu.whut.sept.zuul;

import java.util.Objects;

/** 保存物品的名称、描述和以克为单位的重量。物品创建后属性固定，所在位置单独管理。 */
public final class Item
{
    /** 命令中使用的单词，在同一房间或背包内唯一。 */
    private final String name;
    /** 列出物品时显示的说明。 */
    private final String description;
    /** 物品重量，单位为克，可以为零。 */
    private final int weight;

    /**
     * 创建物品。
     * @param name 以小写英文字母开头，后续可含小写字母、数字、下划线和连字符，{@code all} 为保留字
     * @param description 物品描述
     * @param weight 非负重量，单位克
     * @throws NullPointerException 名称或描述为 {@code null}
     * @throws IllegalArgumentException 名称不符合规则、描述为空白或重量为负数
     */
    public Item(String name, String description, int weight)
    {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(description, "description");
        if (!name.matches("[a-z][a-z0-9_-]*") || name.equals("all")) {
            throw new IllegalArgumentException("Use a lowercase item name other than all");
        }
        if (description.isBlank() || weight < 0) {
            throw new IllegalArgumentException("Description is required and weight must be nonnegative");
        }
        this.name = name;
        this.description = description;
        this.weight = weight;
    }

    /** @return 物品名称，在同一房间内唯一 */
    public String getName() { return name; }

    /** @return 物品描述 */
    public String getDescription() { return description; }

    /** @return 重量，单位克 */
    public int getWeight() { return weight; }

    /** @return 包含名称、重量和描述的展示文本 */
    public String getDisplayString()
    {
        return name + " (" + weight + " g): " + description;
    }
}
