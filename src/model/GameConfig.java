package model;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class GameConfig {
    // Atribut untuk baca config
    private static Properties props = new Properties();

    static {
        // Membaca file game.properties
        try(FileInputStream fls = new FileInputStream("config/game.properties")) {
            props.load(fls);
        } catch(IOException e) {
            System.err.println("ERROR : failed access game.propeties " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Method untuk mengambil data bertipe string dari config
    public static String get(String key) {
        return props.getProperty(key);
    }

    // Method untuk mengambil data bertipe integer dari config
    public static int getInt(String key) {
        return Integer.parseInt(props.getProperty(key));
    }
}
