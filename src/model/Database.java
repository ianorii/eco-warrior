package model;

// Libarry
import java.io.FileInputStream;
import java.io.IOException;

import java.util.Properties;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {
    // Atribut untuk koneksi dan statement query
    private Connection connection;
    private Properties props;       // Atribut untuk baca db.properties

    // Constructor
    public Database() throws SQLException {
        props = new Properties();

        // Membaca file db.properties lalu memasukkan ke dalam props
        try (FileInputStream fls = new FileInputStream("config/db.properties")){
            props.load(fls);
        } catch (IOException e) {
            throw new SQLException("Gagal mengakses db.properties" + e.getMessage(), e);
        }

        // Mengambil value dari setiap key pada db.properties
        String host = props.getProperty("db.host");
        String port = props.getProperty("db.port");
        String name = props.getProperty("db.name");
        String username = props.getProperty("db.username");
        String password = props.getProperty("db.password");

        String url = "jdbc:mysql://" + host + ":" + port + "/" + name;
        this.connection = DriverManager.getConnection(url, username, password);
    }

    // Getter untuk koneksi ke database
    public Connection getConnection() {
        return this.connection;
    }
}
