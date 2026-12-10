package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

/** 验证物品规则和重量单位。 */
class ItemTest
{
    @Test
    void retainsNameDescriptionAndWeight()
    {
        Item item = new Item("key", "brass key", 100);
        assertEquals("key", item.getName());
        assertEquals("brass key", item.getDescription());
        assertEquals(100, item.getWeight());
        assertEquals("key (100 g): brass key", item.getDisplayString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "two words", "all", "Key"})
    void rejectsInvalidAndReservedNames(String name)
    {
        assertThrows(IllegalArgumentException.class, () -> new Item(name, "item", 1));
    }

    @Test
    void rejectsNegativeWeightAndBlankDescription()
    {
        assertThrows(IllegalArgumentException.class, () -> new Item("key", "key", -1));
        assertThrows(IllegalArgumentException.class, () -> new Item("key", " ", 1));
    }

    @Test
    void allowsZeroWeight()
    {
        assertEquals(0, new Item("note", "a note", 0).getWeight());
    }
}
