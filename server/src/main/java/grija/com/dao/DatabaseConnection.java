package grija.com.dao;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

        // singleton: only one connection pool for whole program
        public class DatabaseConnection {

            private static final String URL = "jdbc:mysql://localhost:3306/gym_queue_db";
            private static final String USER = "root";
            private static final String PASSWORD = "password";

            private static DatabaseConnection instance;

            private final HikariDataSource ds;

            // private so nobody can do new DatabaseConnection()
            private DatabaseConnection() {
                HikariConfig config = new HikariConfig();
                config.setJdbcUrl(URL);
                config.setUsername(USER);
                config.setPassword(PASSWORD);
                config.setMaximumPoolSize(10);
                ds = new HikariDataSource(config);
            }

            // synchronized so two threads dont create two pools
            public static synchronized DatabaseConnection getInstance() {
                if (instance == null) {
                    instance = new DatabaseConnection();
                }
                return instance;
            }

            public Connection getConnection() throws SQLException {
                return ds.getConnection();
            }

            public void close() {
                if (!ds.isClosed()) {
                    ds.close();
                }
            }
        }