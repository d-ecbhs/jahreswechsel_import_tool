package io;

import jakarta.annotation.Nonnull;

import java.util.ArrayList;
import java.util.List;

public class Table {
    
    final List<DataRow> rows;
    private final List<String> columnNames;
    
    public Table(@Nonnull List<String> columnNames) {
        this.columnNames = columnNames;
        this.rows = new ArrayList<>();
    }
    
    public void addRow(@Nonnull DataRow row) {
        rows.add(row);
    }
    
    public @Nonnull List<DataRow> rows() {
        return rows;
    }

    public @Nonnull List<String> columns() {
        return columnNames;
    }
}