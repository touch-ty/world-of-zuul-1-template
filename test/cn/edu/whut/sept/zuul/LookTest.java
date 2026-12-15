package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 检查 look 显示当前房间的物品与总重量，连续查看不改变位置或物品。 */
class LookTest
{
    private String play(String input)
    {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new Game(new Scanner(input), new PrintStream(output, true, StandardCharsets.UTF_8)).play();
        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void displaysEveryItemWithDescriptionAndWeight()
    {
        String output = play("look\nquit\n");
        assertTrue(output.contains("key (100 g): a small brass key"));
        assertTrue(output.contains("book (2000 g): a guide to the university"));
        assertTrue(output.contains("Room total: 2100 g"));
    }

    @Test
    void inspectsTheCurrentRoomAfterMoving()
    {
        String output = play("go south\nlook\nquit\n");
        String afterLook = output.substring(output.lastIndexOf("> You are "));
        assertTrue(afterLook.contains("You are in a computing lab."));
        assertTrue(afterLook.contains("laptop (4000 g): a laptop for programming"));
        assertTrue(afterLook.contains("Exits: north east"));
        assertTrue(afterLook.contains("Room total: 4000 g"));
        assertFalse(afterLook.contains("key (100 g)"));
    }

    @Test
    void repeatedLookDoesNotMoveOrChangeItems()
    {
        String output = play("look\nlook\nquit\n");
        assertEquals(3, output.split("Room total: 2100 g", -1).length - 1);
        assertFalse(output.contains("You are in a computing lab."));
    }

    @Test
    void reportsUsageForExtraArgumentAndContinues()
    {
        String output = play("look now\ngo south\nquit\n");
        assertTrue(output.contains("Usage: look"));
        assertTrue(output.contains("in a computing lab"));
        assertTrue(output.contains("Good bye."));
    }

    @Test
    void helpListsLookFromTheCommandRegistry()
    {
        String output = play("help\nquit\n");
        assertTrue(output.contains("go  help  quit  look"));
        assertTrue(output.contains("Use look"));
    }
}
