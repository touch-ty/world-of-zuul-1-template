package cn.edu.whut.sept.zuul;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static cn.edu.whut.sept.zuul.Player.TakeResult.*;
import static org.junit.jupiter.api.Assertions.*;

/** 验证移动历史与物品转移。 */
class PlayerTest
{
    private final Room start = new Room("start");
    private final Room lab = new Room("lab");
    private final Room office = new Room("office");
    private final Room library = new Room("library");
    private final Player player = new Player("Explorer", start);

    @BeforeEach
    void connectRooms()
    {
        start.setExit("south", lab);
        lab.setExit("east", office);
        lab.setExit("west", library);
        lab.setExit("north", start);
    }

    @Test
    void startsWithEmptyHistoryAndCanStillMove()
    {
        assertEquals("Explorer", player.getName());
        assertFalse(player.back());
        assertSame(start, player.getCurrentRoom());
        assertTrue(player.move("south"));
        assertSame(lab, player.getCurrentRoom());
    }

    @Test
    void returnsThroughOneWayExitAndStopsAtStart()
    {
        assertTrue(player.move("south"));
        assertTrue(player.move("east"));
        assertSame(office, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(start, player.getCurrentRoom());
        assertFalse(player.back());
        assertSame(start, player.getCurrentRoom());
    }

    @Test
    void invalidMovePreservesPositionAndExistingHistory()
    {
        assertFalse(player.move("north"));
        assertTrue(player.move("south"));
        assertFalse(player.move("south"));
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(start, player.getCurrentRoom());
        assertFalse(player.back());
    }

    @Test
    void changingDirectionAfterBackKeepsOnlyTheCurrentRoute()
    {
        player.move("south");
        player.move("east");
        assertTrue(player.back());
        assertTrue(player.move("west"));
        assertSame(library, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(start, player.getCurrentRoom());
        assertFalse(player.back());
    }

    @Test
    void walkingToStartDoesNotEraseEarlierVisits()
    {
        player.move("south");
        assertTrue(player.move("north"));
        assertSame(start, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(start, player.getCurrentRoom());
        assertFalse(player.back());
    }

    @Test
    void playersSharingRoomsHaveIndependentRoutes()
    {
        Player other = new Player("Visitor", start);
        player.move("south");
        assertFalse(other.back());
        assertSame(start, other.getCurrentRoom());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(start, player.getCurrentRoom());
    }

    @Test
    void rejectsMissingNameOrStart()
    {
        assertThrows(IllegalArgumentException.class, () -> new Player("  ", start));
        assertThrows(NullPointerException.class, () -> new Player(null, start));
        assertThrows(NullPointerException.class, () -> new Player("Explorer", null));
    }

    @Test
    void startsAtRequestedRoomWithEmptyInventory()
    {
        assertEquals("Explorer", player.getName());
        assertSame(start, player.getCurrentRoom());
        assertEquals(10000, player.getMaxWeight());
        assertEquals(0, player.getCurrentWeight());
        assertTrue(player.getInventoryString().contains("none"));
    }

    @Test
    void pickedUpItemFollowsOnlyItsOwnerWhenMovingAndReturning()
    {
        Player other = new Player("Visitor", start);
        Item key = new Item("key", "brass key", 100);
        start.addItem(key);
        assertEquals(TAKEN, player.take("key"));
        assertEquals(NOT_FOUND, other.take("key"));
        assertTrue(other.getItems().isEmpty());
        assertTrue(player.move("south"));
        assertSame(key, player.getItems().get(0));
        assertNull(lab.getItem("key"));
        assertTrue(player.back());
        assertSame(start, player.getCurrentRoom());
        assertNull(start.getItem("key"));
        assertSame(key, player.getItems().get(0));
        assertEquals(100, player.getCurrentWeight());
    }

    @Test
    void takeAndDropPreserveTheSameItem()
    {
        Item key = new Item("key", "key", 100);
        start.addItem(key);
        assertEquals(TAKEN, player.take("key"));
        assertNull(start.getItem("key"));
        assertSame(key, player.getItems().get(0));
        assertEquals(100, player.getCurrentWeight());
        assertTrue(player.drop("key"));
        assertSame(key, start.getItem("key"));
        assertTrue(player.getItems().isEmpty());
        assertEquals(0, player.getCurrentWeight());
    }

    @Test
    void acceptsExactlyCapacityAndRejectsOneMoreGram()
    {
        Item heavy = new Item("heavy", "exact capacity", 10000);
        Item extra = new Item("extra", "one gram", 1);
        start.addItem(heavy);
        start.addItem(extra);
        assertEquals(TAKEN, player.take("heavy"));
        assertEquals(TOO_HEAVY, player.take("extra"));
        assertSame(extra, start.getItem("extra"));
        assertEquals(10000, player.getCurrentWeight());
        assertEquals(1, player.getItems().size());
    }

    @Test
    void missingItemLeavesRoomAndBackpackUnchanged()
    {
        assertEquals(NOT_FOUND, player.take("missing"));
        assertTrue(player.getItems().isEmpty());
        assertTrue(start.getItems().isEmpty());
    }

    @Test
    void droppingAnItemNotCarriedDoesNotRemoveItFromTheRoom()
    {
        Item book = new Item("book", "guide", 2000);
        Item key = new Item("key", "brass key", 100);
        start.addItem(book);
        start.addItem(key);
        player.take("book");
        assertFalse(player.drop("key"));
        assertEquals(List.of(book), player.getItems());
        assertEquals(List.of(key), start.getItems());
    }

    @Test
    void droppingAllTransfersEveryItemAndResetsWeight()
    {
        Item key = new Item("key", "key", 100);
        Item book = new Item("book", "book", 2000);
        Item laptop = new Item("laptop", "laptop", 4000);
        start.addItem(key);
        start.addItem(book);
        lab.addItem(laptop);
        player.take("book");
        player.take("key");
        player.move("south");
        assertTrue(player.dropAll());
        assertEquals(List.of(laptop, book, key), lab.getItems());
        assertEquals(6100, lab.getTotalWeight());
        assertTrue(player.getItems().isEmpty());
        assertEquals(0, player.getCurrentWeight());
        assertTrue(player.dropAll());
        assertEquals(List.of(laptop, book, key), lab.getItems());
        assertTrue(player.back());
        assertTrue(start.getItems().isEmpty());
        assertEquals(6100, lab.getTotalWeight());
    }

    @Test
    void takingSameNamedItemInAnotherRoomDoesNotReplaceInventory()
    {
        Item first = new Item("key", "first", 100);
        Item second = new Item("key", "second", 200);
        start.addItem(first);
        lab.addItem(second);
        player.take("key");
        player.move("south");
        assertEquals(DUPLICATE, player.take("key"));
        assertSame(first, player.getItems().get(0));
        assertSame(second, lab.getItem("key"));
        assertEquals(100, player.getCurrentWeight());
        assertEquals(200, lab.getTotalWeight());
        assertFalse(player.drop("key"));
        assertSame(first, player.getItems().get(0));
        assertSame(second, lab.getItem("key"));
    }

    @Test
    void lastItemConflictCancelsTheEntireDropWithoutReorderingEitherList()
    {
        Item book = new Item("book", "guide", 2000);
        Item key = new Item("key", "first", 100);
        Item otherKey = new Item("key", "second", 200);
        start.addItem(book);
        start.addItem(key);
        lab.addItem(otherKey);
        player.take("book");
        player.take("key");
        player.move("south");
        assertFalse(player.dropAll());
        assertEquals(List.of(book, key), player.getItems());
        assertEquals(List.of(otherKey), lab.getItems());
        assertEquals(2100, player.getCurrentWeight());
        assertEquals(200, lab.getTotalWeight());
        assertTrue(player.back());
        assertTrue(player.dropAll());
        assertEquals(List.of(book, key), start.getItems());
        assertSame(otherKey, lab.getItem("key"));
    }

    @Test
    void inventoryCannotBeChangedThroughSnapshot()
    {
        Item key = new Item("key", "key", 100);
        start.addItem(key);
        var before = player.getItems();
        assertEquals(TAKEN, player.take("key"));
        assertTrue(before.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> player.getItems().clear());
        assertSame(key, player.getItems().get(0));
    }

    @Test
    void capacityCheckAvoidsIntegerOverflow()
    {
        Player large = new Player("Explorer", start, Integer.MAX_VALUE);
        start.addItem(new Item("heavy", "heavy", Integer.MAX_VALUE));
        start.addItem(new Item("extra", "extra", 1));
        assertEquals(TAKEN, large.take("heavy"));
        assertEquals(TOO_HEAVY, large.take("extra"));
        assertEquals(Integer.MAX_VALUE, large.getCurrentWeight());
    }

    @Test
    void allowsZeroWeightItemAtFullCapacity()
    {
        start.addItem(new Item("heavy", "heavy", 10000));
        start.addItem(new Item("note", "note", 0));
        assertEquals(TAKEN, player.take("heavy"));
        assertEquals(TAKEN, player.take("note"));
        assertEquals(2, player.getItems().size());
    }

    @Test
    void rejectsInvalidPlayerConfiguration()
    {
        assertThrows(IllegalArgumentException.class, () -> new Player("", start, 10));
        assertThrows(IllegalArgumentException.class, () -> new Player("Explorer", start, 0));
    }
}
