/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : AchievementRepository.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak repositori data achievement untuk memisahkan Presenter
             dari implementasi konkret akses database (TachievementDAO).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import java.util.List;
import java.util.Optional;

import model.Tachievement;

/**
 * Kontrak repositori data achievement untuk memisahkan layer Presenter
 * dari implementasi akses data konkret (DAO/database).
 */
public interface AchievementRepository {
    /**
     * Menyimpan data achievement baru ke penyimpanan.
     *
     * @param tachievement objek model achievement baru
     * @return true jika berhasil disimpan
     */
    boolean insert(Tachievement tachievement);

    /**
     * Mengambil seluruh daftar achievement yang tersimpan.
     *
     * @return list objek Tachievement
     */
    List<Tachievement> read();

    /**
     * Mencari satu data achievement berdasarkan username.
     *
     * @param username nama pemain yang dicari
     * @return Optional berisi Tachievement jika ditemukan
     */
    Optional<Tachievement> readByUsername(String username);

    /**
     * Memperbarui data achievement berdasarkan username.
     *
     * @param username     username target yang diperbarui
     * @param tachievement data achievement terbaru
     * @return true jika berhasil diperbarui
     */
    boolean update(String username, Tachievement tachievement);

    /**
     * Menghapus seluruh data skor/achievement yang tersimpan.
     *
     * @return true jika berhasil dihapus
     */
    boolean deleteAll();
}
