import io.FixedWidthColumn;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;


/**
 * Unit tests for FixedWidthColumn.
 * Tests constructor validation and helper methods (length, zeroBasedStart, zeroBasedEndExclusive).
 */
public class FixedWidthColumnTest {

    @Test
    void validColumn() {
        var c = new FixedWidthColumn("A", 1, 3);
        assertEquals(3, c.length());
        assertEquals(0, c.zeroBasedStart());
        assertEquals(3, c.zeroBasedEndExclusive());
    }

    @Test
    void nullNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> new FixedWidthColumn(null, 1, 2));
    }

    @Test
    void blankNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> new FixedWidthColumn("   ", 1, 2));
    }

    @Test
    void startLessThanOneThrows() {
        assertThrows(IllegalArgumentException.class, () -> new FixedWidthColumn("A", 0, 2));
    }

    @Test
    void endBeforeStartThrows() {
        assertThrows(IllegalArgumentException.class, () -> new FixedWidthColumn("A", 5, 4));
    }

    @Test
    void lengthCalculationEdgeCase() {
        var c = new FixedWidthColumn("X", 5, 5);
        assertEquals(1, c.length());
        assertEquals(4, c.zeroBasedStart());
        assertEquals(5, c.zeroBasedEndExclusive());
    }
}