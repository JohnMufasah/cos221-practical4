package com.chinook.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseManager {

    private static DatabaseManager instance;

    private String url;
    private String username;
    private String password;

    private DatabaseManager() {
        String proto    = getEnv("CHINOOK_DB_PROTO",    "jdbc:mysql");
        String host     = getEnv("CHINOOK_DB_HOST",     "localhost");
        String port     = getEnv("CHINOOK_DB_PORT",     "3306");
        String dbName   = getEnv("CHINOOK_DB_NAME",     "chinook");
        this.username   = getEnv("CHINOOK_DB_USERNAME", "root");
        this.password   = getEnv("CHINOOK_DB_PASSWORD", "");
        this.url = proto + "://" + host + ":" + port + "/" + dbName
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    public static DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    // Returns a brand new connection every time - caller must close it
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    private String getEnv(String key, String defaultValue) {
        String val = System.getenv(key);
        return (val != null && !val.isEmpty()) ? val : defaultValue;
    }

    public void close() {
        // Nothing to close centrally anymore - each connection is closed by its caller
    }
}
