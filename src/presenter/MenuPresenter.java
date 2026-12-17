/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : MenuPresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk menangani logika pada halaman menu
             utama (tabel achievement, play, setting, dan exit)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import presenter.contract.AchievementRepository;
import presenter.contract.MenuPresenterContract;
import presenter.contract.PageNavigator;
import view.contract.MenuViewContract;

import java.util.List;  // Interface untuk menampung hasil read() berupa kumpulan data

import model.PlayerSession;
import model.Tachievement;      // Model data achievement pemain

/**
 * Presenter halaman Menu utama yang mengelola pemuatan tabel achievement,
 * validasi/registrasi pemain saat menekan Play, serta navigasi ke Setting dan keluar aplikasi.
 */
public class MenuPresenter implements MenuPresenterContract {
    private PageNavigator frame;        // Navigator untuk perpindahan antar halaman
    private MenuViewContract view;     // Kontrak view menu yang ditangani
    private AchievementRepository repo; // Kontrak akses data achievement
    private PlayerSession session;      // Penyimpan username pemain aktif
    private SoundManager soundManager;  // Pengelola BGM untuk halaman Menu & Settings

    /**
     * Constructor : menghubungkan presenter dengan view dan sumber data melalui kontrak interface.
     *
     * @param frame navigator perpindahan halaman aplikasi
     * @param view  kontrak view menu yang akan dikendalikan
     * @param repo  kontrak repositori untuk membaca/menyimpan data achievement
     */
    public MenuPresenter(PageNavigator frame, MenuViewContract view, AchievementRepository repo) {
        this(frame, view, repo, null, null);
    }

    /**
     * Constructor dengan {@link PlayerSession} untuk meneruskan username aktif ke sesi game.
     */
    public MenuPresenter(PageNavigator frame, MenuViewContract view, AchievementRepository repo, PlayerSession session) {
        this(frame, view, repo, session, null);
    }

    /**
     * Constructor lengkap dengan {@link SoundManager} bersama untuk memutar BGM di Menu.
     */
    public MenuPresenter(PageNavigator frame, MenuViewContract view, AchievementRepository repo,
                         PlayerSession session, SoundManager soundManager) {
        this.frame = frame;
        this.view = view;
        this.repo = repo;
        this.session = session;
        this.soundManager = (soundManager != null) ? soundManager : new SoundManager();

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

    @Override
    public void onViewShown() {
        loadTable();
        if (soundManager != null) {
            soundManager.startBgm();
        }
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

        if (session != null) {
            session.setActiveUsername(username);
        }

        if (soundManager != null) {
            soundManager.stopBgm();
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
        if (soundManager != null) {
            soundManager.dispose();
        }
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
