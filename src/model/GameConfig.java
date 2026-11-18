/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameConfig.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class utilitas untuk membaca konfigurasi permainan dari
             config/game.properties
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.io.FileInputStream; // Untuk membuka dan membaca file konfigurasi
import java.io.IOException;     // Exception saat file konfigurasi gagal dibaca
import java.util.Properties;    // Untuk menyimpan pasangan key-value dari file .properties

public class GameConfig {
    // Atribut untuk baca config, static agar hanya dimuat sekali untuk seluruh program
    private static Properties props = new Properties();

    // Static block : dijalankan sekali saat class pertama kali digunakan
    static {
        // Membaca file game.properties
        try (FileInputStream fls = new FileInputStream("config/game.properties")) {
            props.load(fls);
        } catch (IOException e) {
            // Menampilkan pesan error jika config tidak ditemukan / gagal dibaca
            System.err.println("ERROR : failed access game.propeties " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Method untuk mengambil data bertipe string dari config.
     *
     * @param key nama key pada game.properties
     * @return value dari key tersebut
     */
    public static String get(String key) {
        return props.getProperty(key);
    }

    /**
     * Method untuk mengambil data bertipe integer dari config.
     *
     * @param key nama key pada game.properties
     * @return value dari key tersebut dalam bentuk int
     */
    public static int getInt(String key) {
        return Integer.parseInt(props.getProperty(key));
    }
}
