package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 保存玩家姓名、位置、移动历史和背包。移动和返回只改变路线，随身物品始终由玩家保管。 */
public class Player
{
    /** 默认背包容量，单位为克。 */
    private static final int DEFAULT_MAX_WEIGHT = 10_000;

    /** 拾取结果，用于区分失败原因。 */
    public enum TakeResult
    {
        /** 已转移到背包。 */
        TAKEN,
        /** 当前房间没有该物品。 */
        NOT_FOUND,
        /** 加入物品后超过上限。 */
        TOO_HEAVY,
        /** 背包已有同名物品。 */
        DUPLICATE
    }

    /** 玩家姓名。 */
    private final String name;
    /** 该玩家能够携带的最大总重量，单位为克。 */
    private final int maxWeight;
    /** 按拾取顺序保存物品，用名称查找物品和检查重名。 */
    private final Map<String, Item> inventory = new LinkedHashMap<>();
    /** 栈顶保存上次成功移动前的位置，允许同一地点重复出现。 */
    private final Deque<Room> history = new ArrayDeque<>();
    /** 玩家所在的房间，决定可以使用的出口和可以拾取的物品。 */
    private Room currentRoom;

    /**
     * 创建背包为空、负重上限为 10000 克的玩家。
     * @param name 玩家姓名
     * @param start 初始房间
     * @throws IllegalArgumentException 姓名为空白时抛出
     * @throws NullPointerException 姓名或起点为 null 时抛出
     */
    public Player(String name, Room start)
    {
        this(name, start, DEFAULT_MAX_WEIGHT);
    }

    /**
     * 指定玩家的起点与背包负重上限。
     * @param name 玩家姓名
     * @param start 初始房间
     * @param maxWeight 负重上限，单位克
     * @throws IllegalArgumentException 姓名为空白或负重上限非正时抛出
     * @throws NullPointerException 姓名或起点为 null 时抛出
     */
    public Player(String name, Room start, int maxWeight)
    {
        this.name = Objects.requireNonNull(name, "name");
        currentRoom = Objects.requireNonNull(start, "start");
        if (name.isBlank() || maxWeight <= 0) {
            throw new IllegalArgumentException("Name and positive capacity are required");
        }
        this.maxWeight = maxWeight;
    }

    /** @return 玩家姓名 */
    public String getName() { return name; }

    /** @return 当前所在房间 */
    public Room getCurrentRoom() { return currentRoom; }

    /** @return 背包负重上限，单位克 */
    public int getMaxWeight() { return maxWeight; }

    /** @return 当前背包重量，单位克，所有物品的总重量不超过负重上限 */
    public int getCurrentWeight()
    {
        return inventory.values().stream().mapToInt(Item::getWeight).sum();
    }

    /** @return 不可修改的背包物品快照 */
    public List<Item> getItems() { return List.copyOf(inventory.values()); }

    /**
     * 经指定出口移动，仅成功时将原房间加入历史。
     * @param direction 出口方向
     * @return 移动成功时返回 true
     */
    public boolean move(String direction)
    {
        Room next = currentRoom.getExit(direction);
        if (next == null) { return false; }
        history.push(currentRoom);
        currentRoom = next;
        return true;
    }

    /**
     * 取出最近一次成功移动前的房间。返回时不记录离开的房间，避免在两地之间反复跳转。
     * @return 存在历史并完成返回时为 true
     */
    public boolean back()
    {
        if (history.isEmpty()) { return false; }
        currentRoom = history.pop();
        return true;
    }

    /**
     * 校验存在性、重名和重量后，将物品从房间转到背包。
     * @param itemName 待拾取物品名称
     * @return 拾取结果，失败时两个容器均不改变
     */
    public TakeResult take(String itemName)
    {
        Item item = currentRoom.getItem(itemName);
        if (item == null) { return TakeResult.NOT_FOUND; }
        if (inventory.containsKey(itemName)) { return TakeResult.DUPLICATE; }
        // 采用减法比较，避免大整数重量相加溢出。
        if (item.getWeight() > maxWeight - getCurrentWeight()) {
            return TakeResult.TOO_HEAVY;
        }
        currentRoom.removeItem(itemName);
        inventory.put(itemName, item);
        return TakeResult.TAKEN;
    }

    /**
     * 将随身物品放入当前房间。只有房间接收成功后，才从背包移除原物品。
     * @param itemName 待丢弃物品名称
     * @return 转移成功时返回 true
     */
    public boolean drop(String itemName)
    {
        Item item = inventory.get(itemName);
        if (item == null || !currentRoom.addItem(item)) { return false; }
        inventory.remove(itemName);
        return true;
    }

    /**
     * 按拾取顺序把全部物品放入当前房间。有任何同名冲突时，两份清单均保持原样。
     * @return 全部转移成功时返回 true，空背包也返回 true
     */
    public boolean dropAll()
    {
        // 先检查整份清单，最后一件重名也不能让前面的物品提前移出背包。
        for (String itemName : inventory.keySet()) {
            if (currentRoom.getItem(itemName) != null) { return false; }
        }
        for (Item item : inventory.values()) {
            currentRoom.addItem(item);
        }
        inventory.clear();
        return true;
    }

    /** @return 背包物品、描述、总重量和上限的展示文本 */
    public String getInventoryString()
    {
        StringBuilder text = new StringBuilder("Carried items:");
        if (inventory.isEmpty()) { text.append(" none"); }
        for (Item item : inventory.values()) {
            text.append("\n  ").append(item.getDisplayString());
        }
        return text.append("\nCarried total: ").append(getCurrentWeight())
                .append(" / ").append(maxWeight).append(" g").toString();
    }
}
