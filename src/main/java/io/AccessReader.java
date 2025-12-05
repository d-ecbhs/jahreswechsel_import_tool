package io;

import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import net.ucanaccess.jdbc.UcanaccessDriver;

public class AccessReader implements AutoCloseable {

    private static String filePath;
    private Connection connection;

    public AccessReader(final @NotNull String mdbFilePath) throws SQLException {
        filePath = mdbFilePath;
        open();
    }

    public void open() throws SQLException {
        connection = DriverManager.getConnection("jdbc:ucanaccess://" + filePath);
    }

    @Override
    public void close() throws SQLException {
        if (connection == null || connection.isClosed()) {
            return;
        }
        connection.close();
    }
    
    public Table readTable(final @NotNull String tableName) {
        Table result = null;
        try {
            result = executeQuery(tableName);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        return  result;
    }
    
    
    private Table executeQuery(final @NotNull String tableName) throws SQLException {
     
        var statement = connection.createStatement();
        var query = MessageFormat.format("SELECT * FROM [{0}]", tableName);
        var resultSet = statement.executeQuery(query);
        var metadata = resultSet.getMetaData();
        var columns = new ArrayList<String>();
        for (int i = 1; i <= metadata.getColumnCount(); i++) {
            columns.add(metadata.getColumnName(i));
        }
        var result = new Table(columns);
        while (resultSet.next()) {
            var row = new DataRow(columns);
            for (var column : columns) {
                var value = resultSet.getString(column);
                row.put(column, value != null ? value.trim() : null);
            }
            result.addRow(row);
        }
        resultSet.close();
        statement.close();
        return result;
    }
}