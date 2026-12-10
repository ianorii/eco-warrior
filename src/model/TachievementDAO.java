/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : TachievementDAO.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class DAO (Data Access Object) untuk operasi CRUD pada
             tabel tachievement di database
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.sql.PreparedStatement; // Statement SQL dengan parameter (?) agar aman dari SQL injection
import java.sql.ResultSet;         // Penampung hasil query SELECT
import java.sql.SQLException;      // Exception saat query database gagal dieksekusi
import java.util.List;             // Interface untuk kumpulan data (hasil read)
import java.util.Optional;         // Wrapper nilai yang mungkin kosong (hasil readByUsername)
import java.util.ArrayList;        // Implementasi List berupa array dinamis

import presenter.AchievementRepository; // Kontrak repositori achievement untuk MVP

/**
 * Class DAO (Data Access Object) untuk menangani operasi CRUD tabel {@code tachievement}
 * di database MySQL serta mengimplementasikan kontrak {@link AchievementRepository}.
 */
public class TachievementDAO implements AchievementRepository {
    private Database database; // Sumber koneksi database yang dipakai untuk setiap query

    /**
     * Constructor : menghubungkan DAO dengan objek database.
     *
     * @param database objek Database yang sudah terkoneksi
     */
    public TachievementDAO(Database database) {
        this.database = database;
    }

    /*
    Beberapa method dijadikan fungsi boolean agar program utama dapat
    mengidentifikasi apakah proses CRUD berhasil dilakukan/tidak
    * true  : proses berhasil
    * false : proses gagal
    */

    /**
     * Menambahkan satu data achievement ke dalam database.
     *
     * @param tachievement objek data yang akan disimpan
     * @return true jika berhasil, false jika gagal
     */
    public boolean insert(Tachievement tachievement) {
        if (database == null || database.getConnection() == null) return false;
        // Query insert dengan 4 parameter sesuai jumlah kolom tabel
        String query = "INSERT INTO tachievement VALUES (?, ?, ?, ?)";

        // try-with-resources : statement otomatis ditutup setelah selesai
        try (PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // Mengisi setiap parameter dengan data dari objek Tachievement
            stmt.setString(1, tachievement.getUsername());
            stmt.setInt(2, tachievement.getDestroyer());
            stmt.setInt(3, tachievement.getFire());
            stmt.setInt(4, tachievement.getAchievement());

            // Eksekusi query setelah data didapatkan
            stmt.executeUpdate();
        } catch (SQLException e) {
            // Proses insert gagal
            System.err.println("Failed insert : " + e.getMessage());
            return false;
        }

        return true;
    }

    /**
     * Mengambil seluruh data achievement dari database.
     *
     * @return List berisi semua data achievement (kosong jika tidak ada data)
     */
    public List<Tachievement> read() {
        // List yang akan menampung data
        List<Tachievement> dTachievements = new ArrayList<>();
        if (database == null || database.getConnection() == null) return dTachievements;

        // Query select untuk mengambil data
        String query = "SELECT * FROM tachievement";

        try (PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // Menyimpan hasil query
            ResultSet res = stmt.executeQuery();

            // Memasukan hasil query ke dalam list
            while (res.next()) {
                // Instansiasi objek tachievement dari satu baris hasil query
                Tachievement t = new Tachievement(
                    res.getString("username"),
                    res.getInt("destroyer"),
                    res.getInt("fire"),
                    res.getInt("achievement")
                );

                dTachievements.add(t);
            }
        } catch (SQLException e) {
            // Proses read gagal, list dikembalikan dalam keadaan kosong
            System.err.println("Failed read : " + e.getMessage());
        }

        return dTachievements;
    }

    /**
     * Mengambil satu data achievement berdasarkan username.
     *
     * @param username nama pemain yang dicari
     * @return Optional berisi data jika ditemukan, atau Optional kosong jika tidak ada
     */
    public Optional<Tachievement> readByUsername(String username) {
        if (database == null || database.getConnection() == null) return Optional.empty();
        // Query select by username
        String query = "SELECT * FROM tachievement WHERE username = ?";

        try (PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            stmt.setString(1, username);

            try (ResultSet res = stmt.executeQuery()) {
                if (res.next()) {
                    // Jika data ditemukan, ubah baris hasil query menjadi objek Tachievement
                    Tachievement t = new Tachievement(
                        res.getString("username"),
                        res.getInt("destroyer"),
                        res.getInt("fire"),
                        res.getInt("achievement")
                    );

                    // Mengembalikan data yang ditemukan
                    return Optional.of(t);
                }
            }
        } catch (SQLException e) {
            // Proses pencarian gagal
            System.err.println("Failed find : " + e.getMessage());
        }

        // Mengembalikan kosong jika data yang dicari tidak ada
        return Optional.empty();
    }

    /**
     * Mengubah data achievement milik username tertentu.
     *
     * @param username     username lama sebagai acuan baris yang diubah
     * @param tachievement objek berisi data baru
     * @return true jika berhasil, false jika gagal
     */
    public boolean update(String username, Tachievement tachievement) {
        if (database == null || database.getConnection() == null) return false;
        // Query update, parameter terakhir adalah username lama (klausa WHERE)
        String query = "UPDATE tachievement SET username = ?, destroyer = ?, fire = ?, achievement = ? WHERE username = ?";

        try (PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // Mengisi data baru
            stmt.setString(1, tachievement.getUsername());
            stmt.setInt(2, tachievement.getDestroyer());
            stmt.setInt(3, tachievement.getFire());
            stmt.setInt(4, tachievement.getAchievement());

            // Menentukan baris yang akan diubah berdasarkan username lama
            stmt.setString(5, username);

            // Eksekusi query setelah data didapatkan
            stmt.executeUpdate();
        } catch (SQLException e) {
            // Proses update gagal
            System.err.println("Failed update : " + e.getMessage());
            return false;
        }

        return true;
    }

    /**
     * Menghapus data achievement berdasarkan username.
     *
     * @param username nama pemain yang datanya akan dihapus
     * @return true jika berhasil, false jika gagal
     */
    public boolean delete(String username) {
        if (database == null || database.getConnection() == null) return false;
        // Query delete
        String query = "DELETE FROM tachievement WHERE username = ?";

        try (PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            // Menentukan baris yang akan dihapus
            stmt.setString(1, username);

            // Eksekusi query
            stmt.executeUpdate();
        } catch (SQLException e) {
            // Proses delete gagal
            System.err.println("Failed delete : " + e.getMessage());
            return false;
        }

        return true;
    }

    /**
     * Menghapus seluruh data achievement dari tabel.
     *
     * @return true jika berhasil, false jika gagal
     */
    @Override
    public boolean deleteAll() {
        if (database == null || database.getConnection() == null) return false;
        String query = "DELETE FROM tachievement";
        try (PreparedStatement stmt = database.getConnection().prepareStatement(query)) {
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Failed deleteAll : " + e.getMessage());
            return false;
        }
        return true;
    }
}
