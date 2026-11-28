/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package db;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    private static final String CONFIG_FILE = "db.properties";
    
    private static final Properties config = loadConfig();

    private static Properties loadConfig() {
        Properties p = new Properties();

        // Defaults
        p.setProperty("db.url", "jdbc:mysql://localhost:3306/G16_ambulance?serverTimezone=Asia/Manila");
        p.setProperty("db.user", "root");
        p.setProperty("db.password", "");

        try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
            p.load(in);
        } catch (IOException e) {
            System.out.println("Note: " + CONFIG_FILE + " was not found in "
                    + System.getProperty("user.dir")
                    + ". Using the defaults (user root, empty password).");
        }
        return p;
    }

    // Opens new connection
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                config.getProperty("db.url"),
                config.getProperty("db.user"),
                config.getProperty("db.password"));
    }
}
