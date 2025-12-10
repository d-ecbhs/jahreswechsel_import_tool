import Austria.LkfDataTypeDefinitions;
import io.DataTypeDefinition;
import io.FixedWidthColumn;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DataTypeDefinition validations.
 */
public class DataTypeDefinitionTest {

    @Test
    void validDefinition() {
        var cols = List.of(new FixedWidthColumn("A", 1, 1), new FixedWidthColumn("B", 2, 3));
        var def = new DataTypeDefinition(cols);
        assertEquals(2, def.getColumnDefinitions().size());
        // returned list is immutable (List.copyOf was used)
        assertThrows(UnsupportedOperationException.class, () -> def.getColumnDefinitions().add(new FixedWidthColumn("C", 4, 4)));
    }

    @Test
    void nullListThrows() {
        assertThrows(NullPointerException.class, () -> new DataTypeDefinition(null));
    }

    @Test
    void emptyListThrows() {
        assertThrows(IllegalArgumentException.class, () -> new DataTypeDefinition(List.of()));
    }

    @Test
    void overlappingThrows() {
        // intervals [1,5] and [4,6] overlap -> should throw
        var cols = List.of(new FixedWidthColumn("A", 1, 5), new FixedWidthColumn("B", 4, 6));
        assertThrows(IllegalArgumentException.class, () -> new DataTypeDefinition(cols));
    }
    

    @Test
    void predefinedDefinitionsExist() {
        assertNotNull(LkfDataTypeDefinitions.TREELIST_DEFINITION);
        assertNotNull(LkfDataTypeDefinitions.LDFLIST_DEFINITION);
    }
}