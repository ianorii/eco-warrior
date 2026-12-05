/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MenuPresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk menangani logika pada halaman menu
             utama (tabel achievement, play, setting, dan exit)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import java.util.List;  // Interface untuk menampung hasil read() berupa kumpulan data

import model.Tachievement;      // Model data achievement pemain

/**
 * Presenter halaman Menu utama yang mengelola pemuatan tabel achievement,
 * validasi/registrasi pemain saat menekan Play, serta navigasi ke Setting dan keluar aplikasi.
 */
public class MenuPresenter implements MenuContract.Presenter {
    private PageNavigator frame;        // Navigator untuk perpindahan antar halaman
    private MenuContract.View view;     // Kontrak view menu yang ditangani
    private AchievementRepository repo; // Kontrak akses data achievement

    /**
     * Constructor : menghubungkan presenter dengan view dan sumber data melalui kontrak interface.
     *
     * @param frame navigator perpindahan halaman aplikasi
     * @param view  kontrak view menu yang akan dikendalikan
     * @param repo  kontrak repositori untuk membaca/menyimpan data achievement
     */
    public MenuPresenter(PageNavigator frame, MenuContract.View view, AchievementRepository repo) {
        this.frame = frame;
        this.view = view;
        this.repo = repo;

        if (view != null) {
            view.setPresenter(this);
        }
    }

    /**
     * Memuat seluruh record achievement dari repositori ke tabel UI.
     */
    @Override
    public void loadTable() {
        Object[] cols = {"username", "destroyer", "fire", "achievement"};
        view.setTable(cols, repo.read());
    }

    /**
     * Memvalidasi username pemain, menambahkan record awal bila pemain baru,
     * lalu menavigasikan layar ke halaman permainan ("GAME").
     *
     * @param username nama pemain dari input form menu
     */
    @Override
    public void onPlayClicked(String username) {
        if (username.isEmpty()) {
            System.err.println("ERROR : username tidak boleh kosong");
            return;
        }

        // Periksa apakah username sudah terdaftar di tabel achievement
        List<Tachievement> list = repo.read();
        boolean isNewPlayer = true;
        for (Tachievement item : list) {
            if (username.equals(item.getUsername())) {
                isNewPlayer = false;
                break;
            }
        }

        // Daftarkan pemain baru dengan nilai statistik awal 0 sebelum memulai game
        if (isNewPlayer) {
            repo.insert(new Tachievement(username, 0, 0, 0));
            loadTable();
        }

        frame.showPage("GAME");
    }

    /**
     * Berpindah ke halaman pengaturan ("SETTING").
     */
    @Override
    public void onSettingClicked() {
        frame.showPage("SETTING");
    }

    /**
     * Mengakhiri proses aplikasi.
     */
    @Override
    public void onExitClicked() {
        System.exit(0);
    }

    /**
     * Menampilkan username yang dipilih dari tabel ke kotak input View.
     *
     * @param username nama pengguna dari baris tabel yang diklik
     */
    @Override
    public void onMouseClicked(String username) {
        view.setUsernameText(username);
    }
}
