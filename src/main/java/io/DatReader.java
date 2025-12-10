package io;

import java.io.*;
import java.nio.charset.Charset;
import java.util.List;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

public class DatReader {

    public static final Charset ANSI = Charset.forName("Cp1252");
    
    private final String filepath;
    private final boolean skipFirstLine;
    private boolean skippedFirstLine = false;
    private final DataTypeDefinition dataTypeDefinition;

    public DatReader(@Nonnull DataTypeDefinition dataTypeDefinition, @Nonnull String filepath, boolean skipFirstLine) {
        this.dataTypeDefinition = dataTypeDefinition;
        this.filepath = filepath;
        this.skipFirstLine = skipFirstLine;
    }

    public @Nonnull List<DataRow> readFile() throws IOException {
        List<DataRow> records = new java.util.ArrayList<>();
        
        try (var reader = new BufferedReader(new FileReader(filepath, ANSI))){
            var line = getNextLine(reader);
            while (line != null) {
                records.add(parseLine(line));
                line = getNextLine(reader);
            }
        }
        return records;
    }

    private @Nonnull DataRow parseLine(final @Nonnull String line) {
        var values = new DataRow(dataTypeDefinition);
        for (var column : dataTypeDefinition.getColumnDefinitions()) {
            var value = getColumn(column, line);
            values.put(column.name(), value);
        }
        return values;
    }

    private @Nonnull String getColumn(final @Nonnull FixedWidthColumn column, final @Nonnull String line) {
        if (line.length() < column.end()) {
            throw new IllegalArgumentException("Line is too short to extract column " + column.name());
        }
        return line.substring(column.zeroBasedStart(), column.zeroBasedEndExclusive()).trim();
    }

    private @Nullable String getNextLine(@Nonnull BufferedReader reader) throws IOException {
        if (skipFirstLine && !skippedFirstLine) {
            skippedFirstLine = true;
            reader.readLine();
        }
        return Utils.sanitizeString(reader.readLine());
    }

    public static @Nonnull List<DataRow> readDatFile(final @Nonnull String filePath, final @Nonnull DataTypeDefinition dataTypeDefinition) throws IOException {
        var datreader = new DatReader(dataTypeDefinition, filePath, false);
        return datreader.readFile();
    }
}