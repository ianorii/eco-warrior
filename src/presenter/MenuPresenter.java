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

        // Set presenter pada view agar view dapat memanggil method presenter
        if (view != null) {
            view.setPresenter(this);
        }
    }

    /**
     * Method untuk menampilkan table dari view.
     * Mengambil seluruh data achievement lalu mengirimkannya ke view.
     */
    @Override
    public void loadTable() {
        // Nama kolom tabel pada halaman menu
        Object[] cols = {"username", "destroyer", "fire", "achievement"};

        // Mengirim nama kolom dan data achievement ke view
        view.setTable(cols, repo.read());
    }

    /**
     * Method ketika play di-klik.
     * Memvalidasi username, lalu menambahkan data awal jika pemain baru.
     *
     * @param username username yang diisi pada halaman menu
     */
    @Override
    public void onPlayClicked(String username) {
        // Username wajib diisi
        if (username.isEmpty()) {
            System.err.println("ERROR : username tidak boleh kosong");
            return;
        }

        // Mengambil seluruh data untuk mengecek apakah username sudah terdaftar
        List<Tachievement> list = repo.read();

        // Cek username pada database
        boolean flag = true;    // true = username belum ditemukan
        int i = 0;

        // Pencarian linear selama data belum habis dan username belum ditemukan
        while (i < list.size() && flag) {
            if (username.equals(list.get(i).getUsername())) {
                flag = false;
            }
            i++;
        }

        if (flag) {
            /*
            Jika username tidak ada
            instansiasi Tachivement ke dalam database
            */
            repo.insert(new Tachievement(username, 0, 0, 0));

            // Perbarui tabel agar data baru langsung tampil
            loadTable();
        }

        // Pindah ke halaman game
        frame.showPage("GAME");
    }

    /**
     * Method ketika settings di-klik : pindah ke halaman pengaturan.
     */
    @Override
    public void onSettingClicked() {
        frame.showPage("SETTING");
    }

    /**
     * Method ketika exit di-klik : menghentikan seluruh aplikasi.
     */
    @Override
    public void onExitClicked() {
        System.exit(0);
    }

    /**
     * Method ketika baris tabel di-klik : mengisi kolom username dengan data tersebut.
     */
    @Override
    public void onMouseClicked(String username) {
        view.setUsernameText(username);
    }
}
