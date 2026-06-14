package com.shopsync.authservice;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class DbInit {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://localhost:5432/postgres";
        String user = "postgres";
        String password = "Malik@1";

        try {
            Class.forName("org.postgresql.Driver");
            try (Connection conn = DriverManager.getConnection(url, user, password);
                 Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("CREATE DATABASE ecommerce_db");
                System.out.println("✅ Database ecommerce_db created successfully!");
            }
        } catch (Exception e) {
            if (e.getMessage().contains("already exists")) {
                System.out.println("✅ Database ecommerce_db already exists.");
            } else {
                System.err.println("❌ Error creating database: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}
