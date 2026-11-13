package repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;

// library
import database.Database;
import model.Tachievement;

public class TachievementRepositories {
    private Database database;
    
    // constructori
    public TachievementRepositories(Database database) {
        this.database = database;
    }

    // Create : menambahkan data ke dalam database
    public void insertTachievement(Tachievement tachievement) throws SQLException {
        String query = "INSERT INTO tachievement VALUES (?, ?, ?, ?)";

        try(PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // mengambil data
            stmt.setString(1, tachievement.getUsername());
            stmt.setInt(2, tachievement.getDestroyer());
            stmt.setInt(3, tachievement.getFire());
            stmt.setInt(4, tachievement.getAchievement());

            // eksekusi query setelah data didapatkan
            stmt.executeUpdate();
        }
    }
}