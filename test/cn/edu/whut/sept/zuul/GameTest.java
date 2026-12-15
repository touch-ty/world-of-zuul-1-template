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
}
