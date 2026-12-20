package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 通过注入输入输出验证完整命令流程。 */
class GameTest
{
    private String play(String input)
    {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new Game(new Scanner(input), new PrintStream(output, true, StandardCharsets.UTF_8)).play();
        return output.toString(StandardCharsets.UTF_8);
    }

    private String playWithTwoKeys(String input)
    {
        Room entrance = new Room("at the entrance");
        Room lab = new Room("in the lab");
        entrance.setExit("south", lab);
        entrance.addItem(new Item("book", "a guide", 2000));
        entrance.addItem(new Item("key", "a brass key", 100));
        lab.addItem(new Item("key", "a steel key", 200));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new Game(new Scanner(input), new PrintStream(output, true, StandardCharsets.UTF_8), entrance).play();
        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void originalMovementAndHelpStillWork()
    {
        String output = play("help\ngo south\ngo east\nquit\n");
        assertTrue(output.contains("go  help  quit"));
        assertTrue(output.contains("in a computing lab"));
        assertTrue(output.contains("in the computing admin office"));
        assertTrue(output.contains("Good bye."));
    }

    @Test
    void reportsMissingAndInvalidDirections()
    {
        String output = play("go\ngo north\nquit\n");
        assertTrue(output.contains("Go where?"));
        assertTrue(output.contains("There is no door!"));
    }

    @Test
    void quitWithArgumentDoesNotEndGame()
    {
        String output = play("quit now\ngo south\nquit\n");
        assertTrue(output.contains("Quit what?"));
        assertTrue(output.contains("in a computing lab"));
    }

    @Test
    void handlesEmptyAndUnknownInput()
    {
        assertTrue(play("\nfly\nquit\n").contains("I don't know what you mean..."));
    }

    @Test
    void emptyInputStreamExitsNormally()
    {
        assertTrue(play("").contains("Good bye."));
    }

    @Test
    void repeatedBackRetracesTheRouteAndReportsEmptyHistory()
    {
        String output = play("go south\ngo east\nback\nback\nback\nquit\n");
        assertEquals(List.of(
                "> You are in a computing lab.",
                "> You are in the computing admin office.",
                "> You are in a computing lab.",
                "> You are outside the main entrance of the university.",
                "> There is no previous room.",
                "> Thank you for playing. Good bye."),
                output.lines().filter(line -> line.startsWith("> ")).toList());
    }

    @Test
    void invalidCommandsAndLookLeaveTheNextBackIntact()
    {
        String output = play("go south\ngo\ngo south\nback now\nlook\nback\nback\nquit\n");
        assertEquals(List.of(
                "> You are in a computing lab.",
                "> Go where?",
                "> There is no door!",
                "> Usage: back",
                "> You are in a computing lab.",
                "> You are outside the main entrance of the university.",
                "> There is no previous room.",
                "> Thank you for playing. Good bye."),
                output.lines().filter(line -> line.startsWith("> ")).toList());
    }

    @Test
    void backShowsTheDestinationExitsAndItems()
    {
        String output = play("go south\ngo east\nback\nquit\n");
        String afterBack = output.substring(output.lastIndexOf("> You are "));
        assertTrue(afterBack.contains("Exits: north east"));
        assertTrue(afterBack.contains("laptop (4000 g)"));
        assertTrue(afterBack.contains("Room total: 4000 g"));
        assertFalse(afterBack.contains("printer"));
    }

    @Test
    void helpListsBackAndExplainsHowToRetraceTheRoute()
    {
        String output = play("help\nquit\n");
        assertTrue(output.contains("look  back"));
        assertTrue(output.contains("Use back to return one step."));
    }

    @Test
    void droppedKeyStaysInTheLabAfterReturningToTheEntrance()
    {
        String output = play("take key\ngo south\ndrop key\nitems\nback\nitems\ngo south\nlook\nquit\n");
        String afterDrop = output.substring(output.indexOf("> Dropped: key"));
        assertEquals(List.of("Room total: 4100 g", "Carried total: 0 / 10000 g",
                "Room total: 2000 g", "Room total: 2000 g", "Carried total: 0 / 10000 g",
                "Room total: 4100 g", "Room total: 4100 g"),
                afterDrop.lines().filter(line -> line.contains(" total: ")).toList());
        String lastLook = afterDrop.substring(afterDrop.lastIndexOf("> You are "));
        assertTrue(lastLook.contains("in a computing lab"));
        assertTrue(lastLook.contains("key (100 g): a small brass key"));
        assertTrue(lastLook.contains("laptop (4000 g)"));
    }

    @Test
    void droppingEverythingReleasesCapacityForThePrinter()
    {
        String output = play("take key\ntake book\ngo south\ngo east\ntake printer\n"
                + "drop all\nitems\ntake printer\nitems\nquit\n");
        assertTrue(output.contains("Too heavy!"));
        String afterDrop = output.substring(output.indexOf("> Dropped all items."));
        assertTrue(afterDrop.contains("Carried items: none"));
        assertTrue(afterDrop.contains("Taken: printer"));
        assertEquals(List.of("Room total: 11100 g", "Carried total: 0 / 10000 g",
                "Room total: 2100 g", "Carried total: 9000 / 10000 g"),
                afterDrop.lines().filter(line -> line.contains(" total: ")).toList());
    }

    @Test
    void invalidDropCommandsPreserveTheBackpackAndAllowAnotherTry()
    {
        String output = play("help\ndrop all\ntake key\ndrop all extra\ndrop book\nitems\n"
                + "drop key\ndrop all\nquit\n");
        assertTrue(output.contains("drop <item> or drop all"));
        assertEquals(2, output.lines().filter(line -> line.equals("> Your backpack is empty.")).count());
        assertFalse(output.contains("Dropped all items."));
        assertTrue(output.contains("Carried total: 100 / 10000 g"));
        assertTrue(output.contains("Dropped: key"));
    }

    @Test
    void itemsShowsTheRoomAndBackpackSeparatelyAfterMovingAndReturning()
    {
        String output = play("take key\nitems\ngo south\nitems\nback\nitems\nquit\n");
        assertTrue(output.contains("Taken: key"));
        assertEquals(List.of(
                "Room total: 2100 g",
                "Room total: 2000 g", "Carried total: 100 / 10000 g",
                "Room total: 4000 g",
                "Room total: 4000 g", "Carried total: 100 / 10000 g",
                "Room total: 2000 g",
                "Room total: 2000 g", "Carried total: 100 / 10000 g"),
                output.lines().filter(line -> line.contains(" total: ")).toList());
        String last = output.substring(output.lastIndexOf("> Room items:"));
        assertEquals(List.of("> Room items:", "  book (2000 g): a guide to the university",
                "Room total: 2000 g", "Carried items:", "  key (100 g): a small brass key",
                "Carried total: 100 / 10000 g"), last.lines().limit(6).toList());
    }

    @Test
    void reportsOverweightWithoutLosingRoomItem()
    {
        String output = play("take book\ngo south\ngo east\ntake printer\nitems\nquit\n");
        String warning = "Too heavy! Capacity: 10000 g.";
        assertTrue(output.contains(warning));
        String afterFailure = output.substring(output.indexOf(warning));
        assertTrue(afterFailure.contains("printer (9000 g): a heavy office printer"));
        assertTrue(afterFailure.contains("Room total: 9000 g"));
        assertTrue(afterFailure.contains("book (2000 g): a guide to the university"));
        assertTrue(afterFailure.contains("Carried total: 2000 / 10000 g"));
    }

    @Test
    void takingAnotherKeyReportsTheConflictAndKeepsBothKeysInPlace()
    {
        String output = playWithTwoKeys("take key\ngo south\ntake key\nitems\nquit\n");
        String warning = "> You already carry an item with that name.";
        assertTrue(output.contains(warning));
        assertEquals(List.of(warning,
                "> Room items:", "  key (200 g): a steel key", "Room total: 200 g",
                "Carried items:", "  key (100 g): a brass key", "Carried total: 100 / 10000 g",
                "> Thank you for playing. Good bye."),
                output.substring(output.indexOf(warning)).lines().toList());
    }

    @Test
    void dropAllReportsLastItemConflictAndSucceedsAfterReturning()
    {
        String output = playWithTwoKeys("take book\ntake key\ngo south\ndrop all\nitems\n"
                + "back\ndrop all\nitems\nquit\n");
        String warning = "> Nothing dropped: a room item has the same name.";
        assertTrue(output.contains(warning));
        String afterConflict = output.substring(output.indexOf(warning));
        assertEquals(List.of(warning,
                "> Room items:", "  key (200 g): a steel key", "Room total: 200 g",
                "Carried items:", "  book (2000 g): a guide", "  key (100 g): a brass key",
                "Carried total: 2100 / 10000 g"),
                afterConflict.lines().takeWhile(line -> !line.startsWith("> You are ")).toList());
        assertTrue(afterConflict.contains("> Dropped all items."));
        assertEquals(List.of("> Room items:", "  book (2000 g): a guide", "  key (100 g): a brass key",
                "Room total: 2100 g", "Carried items: none", "Carried total: 0 / 10000 g",
                "> Thank you for playing. Good bye."),
                afterConflict.substring(afterConflict.lastIndexOf("> Room items:")).lines().toList());
    }

    @Test
    void itemsReportsEmptyRoomAndListsBothPickupsInOrder()
    {
        String output = play("help\nitems\ntake book\ntake key\nitems\nquit\n");
        assertTrue(output.contains("take <item>"));
        assertTrue(output.contains("Use items"));
        assertTrue(output.contains("Carried items: none"));
        String last = output.substring(output.lastIndexOf("> Room items:"));
        assertEquals(List.of("> Room items: none", "Room total: 0 g", "Carried items:",
                "  book (2000 g): a guide to the university", "  key (100 g): a small brass key",
                "Carried total: 2100 / 10000 g"), last.lines().limit(6).toList());
    }

    @Test
    void rejectsMissingArgumentsAndMissingItems()
    {
        String output = play("take\ntake missing\ntake key extra\nitems\nquit\n");
        assertTrue(output.contains("Take what?"));
        assertTrue(output.contains("No such item in this room."));
        assertTrue(output.contains("Carried total: 0 / 10000 g"));
        assertFalse(output.contains("Taken: key"));
    }

    @Test
    void rejectsMissingDropTarget()
    {
        String output = play("drop\ndrop missing\nquit\n");
        assertTrue(output.contains("Drop what?"));
        assertTrue(output.contains("Cannot drop: item not carried"));
    }

    @Test
    void rejectsExtraArgumentsWithoutMoving()
    {
        String output = play("help now\nlook now\nback now\nitems now\ngo south extra\nquit\n");
        for (String command : new String[] {"help", "look", "back", "items"}) {
            assertTrue(output.contains("Usage: " + command));
        }
        assertFalse(output.contains("You are in a computing lab."));
    }
}
