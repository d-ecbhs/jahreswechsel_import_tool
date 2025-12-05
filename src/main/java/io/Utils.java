package io;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Utils {

    public static final Charset ANSI = Charset.forName("Cp1252");
    
    public static void print(Table table) {
        print(table, Integer.MAX_VALUE);
    }
    
    public static void print(Table table, int maxRows) {
        var rows = table.rows().stream().limit(maxRows).toList();
        var columns = table.columns();
        var columnWidths = getColumnWidths(columns, rows);
        printHeaders(table.columns(), columnWidths);
        for (DataRow row : rows) {
            printRow(row, table.columns(), columnWidths);
        }
    }

    private static Map<String, Integer> getColumnWidths(List<String> columnNames, List<DataRow> rows) {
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

    private static void printHeaders(List<String> columnNames, Map<String, Integer> ColumnWidths) {
        List<String> headers = new ArrayList<>();
        for (String colName : columnNames) {
            var width = ColumnWidths.get(colName);
            if (width == 0) {
                continue;
            }
            headers.add(padRight(colName, width));
        }
        System.out.println(String.join("\t", headers));
    }
    
    private static HashMap<String, Integer> getMaxColumnWidthsForRows( List<String> columnNames, List<DataRow> rows) {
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
    

    private static int getColumnHeaderWidth(String columnName) {
        return columnName.length() + 1;
    }

    private static String padRight(String str, int length) {
        return String.format("%-" + length + "s", str);
    }

    private static void printRow(DataRow row, List<String> columnNames, Map<String, Integer> columnWidths) {
        List<String> values = new ArrayList<>();
        for (String colName : columnNames) {
            var width = columnWidths.get(colName);
            if (width == 0) {
                continue;
            }
            var value = padRight(row.get(colName), width);
            values.add(value);
        }
        System.out.println(String.join("\t", values));
    }
}