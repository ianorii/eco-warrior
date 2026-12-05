/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Database.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class untuk mengelola koneksi database MySQL berdasarkan
             konfigurasi pada config/db.properties
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.io.FileInputStream;     // Untuk membuka dan membaca file secara byte
import java.io.IOException;         // Exception saat file gagal dibaca/diakses

import java.util.Properties;        // Untuk menyimpan pasangan key-value dari file .properties

import java.sql.Connection;         // Interface representasi koneksi ke database
import java.sql.DriverManager;      // Untuk membuat koneksi ke database melalui URL JDBC
import java.sql.SQLException;       // Exception saat terjadi kesalahan pada operasi database

/**
 * Class pengelola koneksi JDBC ke database MySQL menggunakan kredensial
 * yang dimuat dari file config/db.properties.
 */
public class Database {
    // Atribut untuk koneksi dan statement query
    private Connection connection;  // Objek koneksi aktif ke database MySQL
    private Properties props;       // Atribut untuk baca db.properties

    /**
     * Constructor : membuka koneksi database menggunakan data dari
     * config/db.properties.
     *
     * @throws SQLException jika file config gagal dibaca atau koneksi gagal dibuat
     */
    public Database() throws SQLException {
        props = new Properties();

        // Membaca file db.properties lalu memasukkan ke dalam props
        try (FileInputStream fls = new FileInputStream("config/db.properties")) {
            props.load(fls);
        } catch (IOException e) {
            // File config tidak ditemukan / tidak bisa dibaca
            throw new SQLException("Gagal mengakses db.properties" + e.getMessage(), e);
        }

        // Mengambil value dari setiap key pada db.properties
        String host     = props.getProperty("db.host");     // Alamat server database
        String port     = props.getProperty("db.port");     // Port server database
        String name     = props.getProperty("db.name");     // Nama database
        String username = props.getProperty("db.username"); // Username database
        String password = props.getProperty("db.password"); // Password database

        // Menyusun URL JDBC dari host, port, dan nama database
        String url = "jdbc:mysql://" + host + ":" + port + "/" + name;

        // Membuka koneksi ke database MySQL
        this.connection = DriverManager.getConnection(url, username, password);
    }

    /**
     * Getter untuk koneksi ke database.
     *
     * @return objek Connection yang sedang aktif
     */
    public Connection getConnection() {
        return this.connection;
    }
}
