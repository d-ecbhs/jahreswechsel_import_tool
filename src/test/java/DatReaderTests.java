import io.DatReader;
import io.DataTypeDefinition;
import io.FixedWidthColumn;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class DatReaderTests {

    private static final Charset CP1252 = Charset.forName("Cp1252");

    private static DataTypeDefinition createTestDefinition() {
        return new DataTypeDefinition(List.of(
                new FixedWidthColumn("A", 1, 3),
                new FixedWidthColumn("B", 4, 10)
        ));
    }
    
    @Test
    void readsSingleLine(@TempDir Path tmp) throws Exception {
        var def = createTestDefinition();

        var file = tmp.resolve("single.dat");
        Files.writeString(file, "abc 123456\n", CP1252);

        var records = DatReader.readDatFile(file.toString(), def);
        assertEquals(1, records.size());
        var rec = records.get(0);
        assertEquals("abc", rec.get("A"));
        assertEquals("123456", rec.get("B"));
    }

    @Test
    void replacesEnDashAndTrims(@TempDir Path tmp) throws Exception {
        var def = createTestDefinition();

        // B contains an EN DASH '\u2013' which should be converted to '-'
        var file = tmp.resolve("endash.dat");
        Files.writeString(file, "abc 12\u201334 67\n", CP1252); // "abc" + "12–34" -> B should become "12-34"

        var records = DatReader.readDatFile(file.toString(), def);
        assertEquals(1, records.size());
        assertEquals("12-34", records.get(0).get("B"));
    }

    @Test
    void replacesSemiColon(@TempDir Path tmp) throws Exception {
        var def = createTestDefinition();


        var file = tmp.resolve("endash.dat");
        Files.writeString(file, "abc 12;34 67\n", CP1252); // "abc" + "12;34" -> B should become "12:34"
        
        var records = DatReader.readDatFile(file.toString(), def);
        assertEquals(1, records.size());
        assertEquals("12:34", records.get(0).get("B"));
    }
    
    @Test
    void skipFirstLineWorks(@TempDir Path tmp) throws Exception {
        var def = createTestDefinition();

        var file = tmp.resolve("skip.dat");
        // header + data line
        Files.writeString(file, """
                A  B       \s
                xyz 789    \s
                """, CP1252);

        var reader = new DatReader(def, file.toString(), true); // skipFirstLine = true
        var records = reader.readFile();
        assertEquals(1, records.size());
        assertEquals("xyz", records.get(0).get("A"));
        assertEquals("789", records.get(0).get("B"));
    }

    @Test
    void tooShortLineThrows(@TempDir Path tmp) throws Exception {
        var def = createTestDefinition();

        var file = tmp.resolve("short.dat");
        Files.writeString(file, "ab col12\n", CP1252); // too short for column B

        assertThrows(IllegalArgumentException.class, () -> DatReader.readDatFile(file.toString(), def));
    }
}