package io;

import jakarta.annotation.Nonnull;

import java.util.HashMap;
import java.util.List;

public class DataRow implements Comparable<DataRow> {
    private final HashMap<String, Integer> columns;
    private String[] content;

    public DataRow(final @Nonnull DataRow dataRow) {
        columns = dataRow.columns;
        content = dataRow.content.clone();
    }
    
    public DataRow(final @Nonnull String[] columnNames) {
        this.columns = new HashMap<>();
        content = new String[columnNames.length];
        for (int i = 0; i < columnNames.length; i++) {
            columns.put(columnNames[i], i);
        }
    }
    
    public DataRow(final @Nonnull List<String> columnNames) {
        this.columns = new HashMap<>();
        content = new String[columnNames.size()];
        for (int i = 0; i < columnNames.size(); i++) {
            columns.put(columnNames.get(i), i);
        }
    }
    public DataRow(final @Nonnull DataTypeDefinition dataTypeDefinition) {
        this.columns = new HashMap<>();
        var colDefs = dataTypeDefinition.getColumnDefinitions();
        content = new String[colDefs.size()];
        for (int i = 0; i < colDefs.size(); i++) {
            columns.put(colDefs.get(i).name(), i);
        }
    }

    public void put(final @Nonnull String columnName, final @Nonnull String value) {
        if (!columns.containsKey(columnName)) {
            throw new IllegalArgumentException("Column " + columnName + " does not exist in row");
        }
        var colIndex = columns.get(columnName);
        content[colIndex] = value;
    }

    public @Nonnull String get(final @Nonnull String columnName) {
        if (!columns.containsKey(columnName)) {
            throw new IllegalArgumentException("Column " + columnName + " does not exist in row");
        }
        var colIndex = columns.get(columnName);
        return content[colIndex];
    }

    public @Nonnull String get(int columnIndex) {
        if (columnIndex < 0 || columnIndex >= content.length) {
            throw new IndexOutOfBoundsException("Column index " + columnIndex + " is out of bounds");
        }
        return content[columnIndex];
    }
    
    public void addColumn(final @Nonnull  String column, final @Nonnull String defaultValue) {
        columns.put(column, columns.size());
        var tmp = new String[columns.size()];
        System.arraycopy(content, 0, tmp, 0, content.length);
        content = tmp;
        content[columns.size() - 1] = defaultValue;
    }
    
    @Override
    public int compareTo(@Nonnull DataRow o) {
        return this.content[0].compareTo(o.content[0]);
    }
  
}