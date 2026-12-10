/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MenuContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak komunikasi MVP untuk halaman Menu utama, mendefinisikan
             interface View dan Presenter secara terpisah dari komponen Swing.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import java.util.List;

import model.Tachievement;

/**
 * Kontrak komunikasi MVP untuk halaman Menu utama, memisahkan kontrak tampilan
 * ({@link View}) dan logika presenter ({@link Presenter}).
 */
public interface MenuContract {

    /**
     * Kontrak View halaman menu yang wajib diimplementasikan oleh UI (MenuPanel).
     */
    interface View {
        /**
         * Menghubungkan presenter ke komponen view menu.
         *
         * @param presenter presenter halaman menu
         */
        void setPresenter(Presenter presenter);

        /**
         * Mengisi tabel achievement pada UI dengan kolom dan daftar data pemain.
         *
         * @param cols array nama kolom tabel
         * @param list daftar data achievement pemain
         */
        void setTable(Object[] cols, List<Tachievement> list);

        /**
         * Memperbarui teks input username pada UI saat baris tabel dipilih.
         *
         * @param username nama pengguna yang dipilih
         */
        void setUsernameText(String username);
    }

    /**
     * Kontrak Presenter halaman menu yang menangani logika bisnis & navigasi.
     */
    interface Presenter {
        /**
         * Memuat seluruh data achievement dari repositori dan mengirimkannya ke View.
         */
        void loadTable();

        /**
         * Dipanggil saat halaman menu kembali tampil di layar untuk menyegarkan tabel skor.
         */
        void onViewShown();

        /**
         * Memproses klik tombol Play dengan memvalidasi username, mendaftarkan pemain baru jika perlu,
         * lalu berpindah ke halaman permainan.
         *
         * @param username nama pemain yang dimasukkan
         */
        void onPlayClicked(String username);

        /**
         * Membuka halaman pengaturan saat tombol Setting diklik.
         */
        void onSettingClicked();

        /**
         * Menutup aplikasi saat tombol Exit diklik.
         */
        void onExitClicked();

        /**
         * Menangani klik baris tabel dengan mengisi field username pada View.
         *
         * @param username username dari baris tabel yang diklik
         */
        void onMouseClicked(String username);
    }
}
