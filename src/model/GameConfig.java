package model;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class GameConfig {
    private Properties props;   // atribut untuk baca config

    // constructor
    public GameConfig() {
        props = new Properties();

        // membaca file game.properties
        try(FileInputStream fls = new FileInputStream("config/game.properties")) {
            props.load(fls);
        } catch(IOException e) {
            System.err.println("ERROR : failed access game.propeties " + e.getMessage());
            e.printStackTrace();
        }
    }
}
