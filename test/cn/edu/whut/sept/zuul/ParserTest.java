package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 检查无效输入和输入结束，并验证新注册的命令可以立即解析、显示和执行。 */
class ParserTest
{
    private final CommandWords commands = new CommandWords();

    private Parser parser(String input)
    {
        commands.register("go", command -> false);
        commands.register("quit", command -> true);
        return new Parser(commands, new Scanner(input),
                new PrintStream(new ByteArrayOutputStream()));
    }

    @Test
    void parsesWhitespaceAndArgument()
    {
        Command result = parser("").parse("  go\t south  ");
        assertEquals("go", result.getCommandWord());
        assertEquals("south", result.getSecondWord());
    }

    @Test
    void rejectsEmptyAndUnknownCommands()
    {
        Parser parser = parser("");
        assertTrue(parser.parse(" \t ").isUnknown());
        assertTrue(parser.parse("fly north").isUnknown());
    }

    @Test
    void rejectsExtraWordsInsteadOfIgnoringThem()
    {
        assertTrue(parser("").parse("quit a b").isUnknown());
    }

    @Test
    void stopsAtEndOfInput()
    {
        Parser parser = parser("quit\n");
        assertEquals("quit", parser.getCommand().getCommandWord());
        assertNull(parser.getCommand());
    }

    @Test
    void newlyRegisteredCommandIsRecognizedWithoutChangingParser()
    {
        Parser parser = parser("");
        commands.register("dance", command -> false);
        assertFalse(parser.parse("dance").isUnknown());
        assertFalse(commands.getHandler("dance").execute(new Command("dance", null)));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        commands.showAll(new PrintStream(output));
        assertTrue(output.toString().contains("dance"));
    }

    @Test
    void rejectsDuplicateAndInvalidNames()
    {
        parser("");
        assertThrows(IllegalArgumentException.class,
                () -> commands.register("go", command -> false));
        assertThrows(IllegalArgumentException.class,
                () -> commands.register("two words", command -> false));
        assertThrows(IllegalArgumentException.class,
                () -> commands.register("", command -> false));
    }
}
