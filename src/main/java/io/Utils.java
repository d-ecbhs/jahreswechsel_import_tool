package io;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import org.apache.commons.lang3.StringUtils;

public class Utils {
    private static final char MICRO_UTF = 0x03BC ;
    private static final char MICRO = 0xB5;
    private static final char EM_DASH = '\u2014';
    private static final char EN_DASH = '\u2013';
    private static final char MINUS = '-';
    private static final char SEMICOLON = ';';
    private static final char COLON = ':';
    private static final char CROSS = '†';
    private static final char PLUS = '+';
    private static final int MAXIMUM_DESCRIPTION_LENGTH = 253;
    
    public static final Charset ANSI = Charset.forName("Cp1252");
    
    public static void print(@Nonnull Table table) {
        print(table, Integer.MAX_VALUE);
    }
    
    public static void print(@Nonnull Table table, int maxRows) {
        var rows = table.rows().stream().limit(maxRows).toList();
        var columns = table.columns();
        var columnWidths = getColumnWidths(columns, rows);
        printHeaders(table.columns(), columnWidths);
        for (DataRow row : rows) {
            printRow(row, table.columns(), columnWidths);
        }
    }

    private static @Nonnull Map<String, Integer> getColumnWidths(@Nonnull List<String> columnNames, @Nonnull List<DataRow> rows) {
        Map<String, Integer> columnWidths = new HashMap<>();
        var columnLengths = getMaxColumnWidthsForRows(columnNames, rows);
        for (String colName : columnNames) {
            var widthFromData = columnLengths.getOrDefault(colName, 0);
            var headerWidth = getColumnHeaderWidth(colName);
            if (widthFromData == 0)  {
                columnWidths.put(colName, 0);
                continue;
            }
            columnWidths.put(colName, Math.max(headerWidth, widthFromData));
        }
        return columnWidths;
    }

    private static void printHeaders(@Nonnull List<String> columnNames,@Nonnull Map<String, Integer> ColumnWidths) {
        List<String> headers = new ArrayList<>();
        for (String colName : columnNames) {
            var width = ColumnWidths.get(colName);
            if (width == 0) {
                continue;
            }
            headers.add(StringUtils.rightPad(colName, width));
        }
        System.out.println(String.join("\t", headers));
    }
    
    private static @Nonnull HashMap<String, Integer> getMaxColumnWidthsForRows(@Nonnull List<String> columnNames, @Nonnull List<DataRow> rows) {
        HashMap<String, Integer> result = new HashMap<>();
        for(var row: rows) {
            for(var col: columnNames) {
                var width = row.get(col).length();
                if(!result.containsKey(col) || width > result.get(col)) {
                    result.put(col, width);
                }
            }
        }
        return result;
    }
    

    private static int getColumnHeaderWidth(@Nonnull String columnName) {
        return columnName.length() + 1;
    }


    private static void printRow(@Nonnull DataRow row, @Nonnull List<String> columnNames, @Nonnull Map<String, Integer> columnWidths) {
        List<String> values = new ArrayList<>();
        for (String colName : columnNames) {
            var width = columnWidths.get(colName);
            if (width == 0) {
                continue;
            }
            var value =  StringUtils.rightPad(row.get(colName), width);
            values.add(value);
        }
        System.out.println(String.join("\t", values));
    }
    
    public static @Nonnull String removeTrailingZeros(@Nonnull String value) {
        while(value.startsWith("0") && value.length() > 1) {
            value = value.substring(1);
        }
        return value;
    }

    /**
     * Replaces invalid characters with alternatives for import compability.
     * 
     * @param line the text to be cleanup up; can be null.
     * @return The line without SEMICOLON, CROSS and EN_DASH; or null.
     */
    public static @Nullable String sanitizeString(@Nullable String line) {
        if (line == null) {
            return null;
        }
        line = line.replace(MICRO_UTF, MICRO);
        line = line.replace(SEMICOLON, COLON);
        line = line.replace(CROSS, PLUS);
        line = line.replace(EM_DASH, MINUS);
        return line.replace(EN_DASH, MINUS);
    }

    /**
     * Replaces invalid characters with alternatives for import compability.
     *
     * @param line the text to be cleanup up
     * @return The line without SEMICOLON, CROSS and EN_DASH
     */
    public static @Nonnull String sanitizeRequiredString(@Nonnull String line) {
        return Objects.requireNonNull(sanitizeString(line));
    }

    /**
     * Replaces invalid characters and truncates the description.
     *
     * @param description the text to be cleanup up; can be null.
     * @return The line without SEMICOLON, CROSS and EN_DASH; or null.
     */
    public static String sanitizeDescription(@Nonnull String description) {
        return StringUtils.truncate(sanitizeRequiredString(description).trim(), MAXIMUM_DESCRIPTION_LENGTH);
    }

    /**
     * Shortens the diagnosis at the right most digit. Skips dots.
     * 
     * @param diagNr a diagnosis number.
     * @return the next best shorter diagnosis number.
     */
    public static String shortenDiagnosisNumber(final @Nonnull String diagNr) {
        var shorterDiag = diagNr.substring(0, diagNr.length() - 1);
        if (shorterDiag.endsWith(".")) {
            return shortenDiagnosisNumber(shorterDiag);
        }
        return shorterDiag;
    }
}