package repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;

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
    public void insert(Tachievement tachievement) throws SQLException {
        // query insert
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

    // READ : ambil data pada database
    public List<Tachievement> read() throws SQLException {
        // list yang akan menampung data
        List<Tachievement> dTachievements = new ArrayList<>();
        
        // query select untuk mengambil data
        String query = "SELECT * FROM tachievement";

        try(PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // menyimpan hasil query
            ResultSet res = stmt.executeQuery();

            // memasukan hasil query ke dalam list
            while(res.next()) {
                // instansiasi objek tachievement
                Tachievement t = new Tachievement(
                    res.getString("username"),
                    res.getInt("destroyer"),
                    res.getInt("fire"),
                    res.getInt("achievement")
                );

                dTachievements.add(t);
            }
        }

        return dTachievements;
    }

    // UPDATE : mengedit data pada database
    public void update(String username, Tachievement tachievement) throws SQLException {
        // query update
        String query = "UPDATE tachievement SET username = ?, destroyer = ?, fire = ?, achievement = ? WHERE username = ?";

        try(PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // mengambil data
            stmt.setString(1, tachievement.getUsername());
            stmt.setInt(2, tachievement.getDestroyer());
            stmt.setInt(3, tachievement.getFire());
            stmt.setInt(4, tachievement.getAchievement());
            stmt.setString(5, username);

            // eksekusi query setelah data didapatkan
            stmt.executeUpdate();
        }
    }

    // DELETE : menghapus data dari tabel
    public void delete(String username) throws SQLException {
        // query delete
        String query = "DELETE FROM tachievement WHERE username = ?";

        try(PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // eksekusi query
            stmt.setString(1, username);
            stmt.executeUpdate();
        }
    }
}