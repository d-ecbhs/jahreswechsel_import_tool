package io;

import jakarta.annotation.Nonnull;
import jdk.jshell.execution.Util;

import java.nio.charset.Charset;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.util.ArrayList;

public class AccessReader implements AutoCloseable {

    private static final String ACCESS_CONNECTIONSTRING = "jdbc:ucanaccess://%s"; 
    private static final String SELECT_STATEMENT = "SELECT * FROM [{0}]";
    private static String filePath;
    private Connection connection;

    public AccessReader(final @Nonnull String mdbFilePath) throws SQLException {
        filePath = mdbFilePath;
        open();
    }

    public void open() throws SQLException {
        connection = DriverManager.getConnection(String.format(ACCESS_CONNECTIONSTRING, filePath));
    }

    @Override
    public void close() throws SQLException {
        if (connection == null || connection.isClosed()) {
            return;
        }
        connection.close();
    }
    
    public @Nonnull Table readTable(final @Nonnull String tableName) throws SQLException {
       return executeSelect(tableName);
    }
    
    
    private @Nonnull Table executeSelect(final @Nonnull String tableName) throws SQLException {
     
        var statement = connection.createStatement();
        var query = MessageFormat.format(SELECT_STATEMENT, tableName);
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
                var value = resultSet.getString(column).trim();
                //var value = new String(bytes, Utils.ANSI);
                row.put(column, value);
            }
            result.addRow(row);
        }
        resultSet.close();
        statement.close();
        return result;
    }
}