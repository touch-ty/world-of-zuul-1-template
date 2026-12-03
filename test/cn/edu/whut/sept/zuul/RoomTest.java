package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 验证房间描述与有向出口。 */
class RoomTest
{
    @Test
    void returnsConnectedRoom()
    {
        Room first = new Room("outside");
        Room second = new Room("inside");
        first.setExit("north", second);
        assertSame(second, first.getExit("north"));
        assertNull(second.getExit("south"));
    }

    @Test
    void returnsNullForMissingExit()
    {
        assertNull(new Room("outside").getExit("unknown"));
    }

    @Test
    void includesDescriptionAndExits()
    {
        Room room = new Room("outside");
        room.setExit("north", new Room("inside"));
        assertEquals("outside", room.getShortDescription());
        assertTrue(room.getLongDescription().contains("You are outside."));
        assertTrue(room.getLongDescription().contains("north"));
    }
}
