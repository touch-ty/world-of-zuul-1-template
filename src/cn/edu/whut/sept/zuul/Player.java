package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/** 保存玩家的位置和走过的路线。每个玩家拥有独立的移动历史。 */
public class Player
{
    private final String name;
    private final Deque<Room> history = new ArrayDeque<>();
    private Room currentRoom;

    /**
     * 将玩家放在起点，初始时没有可返回的上一个房间。
     * @param name 玩家姓名
     * @param start 初始房间
     * @throws IllegalArgumentException 姓名为空白时抛出
     * @throws NullPointerException 姓名或起点为 null 时抛出
     */
    public Player(String name, Room start)
    {
        this.name = Objects.requireNonNull(name, "name");
        currentRoom = Objects.requireNonNull(start, "start");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
    }

    /** @return 玩家姓名 */
    public String getName() { return name; }

    /** @return 当前所在房间 */
    public Room getCurrentRoom() { return currentRoom; }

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
     * 回到最近一次成功移动前的房间，不再次写入历史。
     * @return 存在历史并完成返回时为 true
     */
    public boolean back()
    {
        if (history.isEmpty()) { return false; }
        currentRoom = history.pop();
        return true;
    }
}
