package repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

// library
import database.Database;
import model.Tachievement;

public class TachievementRepositories {
    private Database database;
    
    // constructor
    public TachievementRepositories(Database database) {
        this.database = database;
    }

    /*
    Beberapa method dijadikan fungsi boolean agar program utama dapat
    mengidentifikasi apakah proses CRUD berhasil dilakukan/tidak
    * true : proses berhasil
    * false : proses gagal
    */

    // Create : menambahkan data ke dalam database
    public boolean insert(Tachievement tachievement) {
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
        } catch(SQLException e) {
            System.err.println("Failed insert : " + e.getMessage());
            return false;
        }
        return true;
    }

    // READ : ambil data pada database
    public List<Tachievement> read() {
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
        } catch(SQLException e) {
            System.err.println("Failed read : " + e.getMessage());
        }

        return dTachievements;
    }

    // READ by Username
    public Optional<Tachievement> readByUsername(String username) {
        // query select by username
        String query = "SELECT * FROM tachievement WHERE username = ?";

        try(PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            stmt.setString(1, username);

            try(ResultSet res = stmt.executeQuery()) {
                if(res.next()) {
                    // jika data ditemukan
                    Tachievement t = new Tachievement(
                        res.getString("username"),
                        res.getInt("destroyer"),
                        res.getInt("fire"),
                        res.getInt("achievement")
                    );

                    // mengembalikan data yang ditemukan
                    return Optional.of(t);
                }
            }
        } catch(SQLException e) {
            System.err.println("Failed find : " + e.getMessage());
        }
        // mengembalikan kosong jika data yang dicari tidak ada
        return Optional.empty();
    }

    // UPDATE : mengedit data pada database
    public boolean update(String username, Tachievement tachievement) {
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
        } catch(SQLException e) {
            System.err.println("Failed update : " + e.getMessage());
            return false;
        }
        return true;
    }

    // DELETE : menghapus data dari tabel
    public boolean delete(String username) {
        // query delete
        String query = "DELETE FROM tachievement WHERE username = ?";

        try(PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // eksekusi query
            stmt.setString(1, username);
            stmt.executeUpdate();
        } catch(SQLException e) {
            System.err.println("Failed delete : " + e.getMessage());
            return false;
        }
        return true;
    }
}