package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 在有单向出口和岔路的地图上验证移动历史。 */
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
}
