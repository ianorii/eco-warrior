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

/**
 * Class utilitas statis untuk membaca konfigurasi permainan dari file config/game.properties.
 */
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
     * Mengambil nilai String dengan fallback default jika key tidak ditemukan.
     */
    public static String get(String key, String defaultVal) {
        String val = props.getProperty(key);
        return (val != null) ? val.trim() : defaultVal;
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

    /**
     * Mengambil nilai integer dengan fallback default jika key kosong/tidak valid.
     */
    public static int getInt(String key, int defaultVal) {
        String val = props.getProperty(key);
        if (val == null || val.trim().isEmpty()) {
            return defaultVal;
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    /**
     * Mengambil nilai double dengan fallback default jika key kosong/tidak valid.
     */
    public static double getDouble(String key, double defaultVal) {
        String val = props.getProperty(key);
        if (val == null || val.trim().isEmpty()) {
            return defaultVal;
        }
        try {
            return Double.parseDouble(val.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    /**
     * Mengambil nilai boolean dengan fallback default.
     */
    public static boolean getBoolean(String key, boolean defaultVal) {
        String val = props.getProperty(key);
        if (val == null || val.trim().isEmpty()) {
            return defaultVal;
        }
        return Boolean.parseBoolean(val.trim());
    }
}
