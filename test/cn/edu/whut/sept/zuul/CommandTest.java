package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 验证命令值对象的已有行为。 */
class CommandTest
{
    @Test
    void preservesCommandAndArgument()
    {
        Command command = new Command("go", "south");
        assertEquals("go", command.getCommandWord());
        assertEquals("south", command.getSecondWord());
        assertTrue(command.hasSecondWord());
        assertFalse(command.isUnknown());
    }

    @Test
    void representsUnknownCommand()
    {
        Command command = new Command(null, null);
        assertTrue(command.isUnknown());
        assertFalse(command.hasSecondWord());
    }
}
