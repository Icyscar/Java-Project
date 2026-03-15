/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    public static Connection connect() {
        Connection conn = null;

        try {
            String url = "jdbc:oracle:thin:@127.0.0.1:1521/free";
            String user = "C##achu";     
            String password = "achu"; 

            conn = DriverManager.getConnection(url, user, password);
            System.out.println("Connected to Oracle Database!");

        } catch (SQLException e) {
            System.out.println("Connection Failed: " + e.getMessage());
        }

        return conn;
    }
}
