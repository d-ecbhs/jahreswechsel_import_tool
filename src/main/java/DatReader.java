import java.io.*;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import org.jetbrains.annotations.NotNull;

public class DatReader {

    private static final Charset ANSI = Charset.forName("Cp1252");

    private static final char EN_DASH = '\u2013';
    private static final char MINUS = '-';
    private static final char SEMICOLON = ';';
    private static final char COLON = ':';
    
    private final String filepath;
    private final boolean skipFirstLine;
    private boolean skippedFirstLine = false;
    private final DataTypeDefinition dataTypeDefinition;

    public DatReader(@NotNull DataTypeDefinition dataTypeDefinition, @NotNull String filepath, boolean skipFirstLine) {
        this.dataTypeDefinition = dataTypeDefinition;
        this.filepath = filepath;
        this.skipFirstLine = skipFirstLine;
    }

    public List<Map<String, String>> readFile() throws IOException {
        var file = new File(filepath);
        List<Map<String, String>> records = new java.util.ArrayList<>();
        
        try (var reader = new BufferedReader(new FileReader(file, ANSI))){
            var line = getNextLine(reader);
            while (line != null) {

                records.add(parseLine(line));
                line = getNextLine(reader);
            }
        }
        return records;
    }

    private Map<String, String> parseLine(final @NotNull String line) {
        Map<String, String> values = new HashMap<>();
        for (var column : dataTypeDefinition.getColumnDefinitions()) {
            var value = getColumn(column, line);
            values.put(column.name(), value);
        }
        return values;
    }

    private String getColumn(final @NotNull FixedWidthColumn column, final @NotNull String line) {
        if (line.length() < column.end()) {
            throw new IllegalArgumentException("Line is too short to extract column " + column.name());
        }
        return line.substring(column.zeroBasedStart(), column.zeroBasedEndExclusive()).trim();
    }

    private String getNextLine(@NotNull BufferedReader reader) throws IOException {
        if (skipFirstLine && !skippedFirstLine) {
            skippedFirstLine = true;
            reader.readLine();
        }
        return cleanUpLine(reader.readLine());
    }
    
    private String cleanUpLine(String line) {
        if (line == null) {
            return null;
        }
        line = line.replace(SEMICOLON, COLON);
        return line.replace(EN_DASH, MINUS);
    }
    
    public static List<Map<String, String>> readDatFile(final @NotNull String filePath, final @NotNull DataTypeDefinition dataTypeDefinition) throws IOException {
        var datreader = new DatReader(dataTypeDefinition, filePath, false);
        return datreader.readFile();

    }
}