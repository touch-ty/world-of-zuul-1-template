package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 检查有向出口、物品重名、只读快照和总重量的边界。 */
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

    @Test
    void listsMultipleItemsAndTheirTotalWeight()
    {
        Room room = new Room("outside");
        room.addItem(new Item("key", "brass key", 100));
        room.addItem(new Item("book", "guide book", 2000));
        assertEquals(2100, room.getTotalWeight());
        assertTrue(room.getLongDescription().contains("key (100 g): brass key"));
        assertTrue(room.getLongDescription().contains("book (2000 g): guide book"));
        assertTrue(room.getItemString().contains("Room total: 2100 g"));
    }

    @Test
    void duplicateNameDoesNotOverwriteExistingItem()
    {
        Room room = new Room("outside");
        Item original = new Item("key", "original", 100);
        assertTrue(room.addItem(original));
        assertFalse(room.addItem(new Item("key", "other", 200)));
        assertSame(original, room.getItem("key"));
        assertSame(original, room.removeItem("key"));
        assertNull(room.getItem("key"));
        assertTrue(room.getItemString().contains("none"));
    }

    @Test
    void itemSnapshotIsReadOnlyAndStable()
    {
        Room room = new Room("outside");
        var snapshot = room.getItems();
        room.addItem(new Item("key", "key", 100));
        assertTrue(snapshot.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> room.getItems().clear());
        assertEquals(1, room.getItems().size());
    }

    @Test
    void roomWeightDoesNotOverflowInt()
    {
        Room room = new Room("outside");
        room.addItem(new Item("first", "first", Integer.MAX_VALUE));
        room.addItem(new Item("second", "second", Integer.MAX_VALUE));
        assertEquals(2L * Integer.MAX_VALUE, room.getTotalWeight());
    }
}
