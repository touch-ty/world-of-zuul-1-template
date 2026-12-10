package cn.edu.whut.sept.zuul;

import java.util.Objects;

/** 不可变物品，使用整数克保存重量。 */
public final class Item
{
    private final String name;
    private final String description;
    private final int weight;

    /**
     * 创建物品。
     * @param name 用于命令的单词名称，all 为保留字
     * @param description 物品描述
     * @param weight 非负重量，单位克
     * @throws IllegalArgumentException 名称、描述或重量无效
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

    /** @return 命令使用的唯一名称 */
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
