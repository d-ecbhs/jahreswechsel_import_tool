package io;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class Table {
    
    final List<DataRow> rows;
    private final List<String> columnNames;
    
    public Table(List<String> columnNames) {
        this.columnNames = columnNames;
        this.rows = new ArrayList<>();
    }
    
    public void addRow(DataRow row) {
        rows.add(row);
    }

    public void addColumn(final @NotNull String column, final @NotNull String defaultValue) {
        columnNames.add(column);
        rows.stream().forEach(row -> row.addColumn(column, defaultValue));
    }
    public List<DataRow> rows() {
        return rows;
    }

    public List<String> columns() {
        return columnNames;
    }
}