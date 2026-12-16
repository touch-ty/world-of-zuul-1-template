package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 地图中的一个地点。出口按方向查找，物品按名称查找，两者都按加入顺序显示。 */
public class Room
{
    /** 描述房间位置的短语。 */
    private final String description;
    /** 按方向查找相邻房间，未设置的方向不可通行。 */
    private final Map<String, Room> exits = new LinkedHashMap<>();
    /** 按加入顺序保存房间内的物品，名称在房间内唯一。 */
    private final Map<String, Item> items = new LinkedHashMap<>();

    /**
     * 创建没有出口和物品的房间。
     * @param description 房间位置描述
     */
    public Room(String description)
    {
        this.description = Objects.requireNonNull(description, "description");
    }

    /**
     * 添加或更新一个方向的出口。需要双向通行时，还要在目标房间设置返回的出口。
     * @param direction 方向名称
     * @param neighbor 目标房间
     */
    public void setExit(String direction, Room neighbor)
    {
        exits.put(Objects.requireNonNull(direction), Objects.requireNonNull(neighbor));
    }

    /** @return 房间位置描述 */
    public String getShortDescription()
    {
        return description;
    }

    /** @return 包含位置、出口、所有物品及总重量的描述 */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString() + "\n" + getItemString();
    }

    /** @return 按设置顺序排列的出口列表 */
    private String getExitString()
    {
        return "Exits: " + String.join(" ", exits.keySet());
    }

    /**
     * 查找一个出口。
     * @param direction 方向名称
     * @return 对应房间，无出口时为 null
     */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }

    /**
     * 将物品放入房间，不覆盖已有同名物品。
     * @param item 待放入物品
     * @return 添加成功时返回 true
     */
    public boolean addItem(Item item)
    {
        Objects.requireNonNull(item, "item");
        return items.putIfAbsent(item.getName(), item) == null;
    }

    /**
     * 按名称查询物品。
     * @param name 物品名称
     * @return 物品，不存在时为 null
     */
    public Item getItem(String name) { return items.get(name); }

    /**
     * 从房间移除物品。
     * @param name 物品名称
     * @return 被移除的物品，不存在时为 null
     */
    public Item removeItem(String name) { return items.remove(name); }

    /** @return 按加入顺序排列的只读快照，之后增删房间物品不会改变此列表 */
    public List<Item> getItems() { return List.copyOf(items.values()); }

    /** @return 房间物品总重量，使用 long 防止多个物品累加溢出 */
    public long getTotalWeight()
    {
        return items.values().stream().mapToLong(Item::getWeight).sum();
    }

    /** @return 当前物品、描述和总重量的展示文本 */
    public String getItemString()
    {
        StringBuilder text = new StringBuilder("Room items:");
        if (items.isEmpty()) {
            text.append(" none");
        }
        for (Item item : items.values()) {
            text.append("\n  ").append(item.getDisplayString());
        }
        return text.append("\nRoom total: ").append(getTotalWeight()).append(" g").toString();
    }
}
