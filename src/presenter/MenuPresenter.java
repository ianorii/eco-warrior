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

        if (view != null) {
            view.setPresenter(this);
        }
    }

    @Override
    public void loadTable() {
        Object[] cols = {"username", "destroyer", "fire", "achievement"};
        view.setTable(cols, repo.read());
    }

    @Override
    public void onPlayClicked(String username) {
        if (username.isEmpty()) {
            System.err.println("ERROR : username tidak boleh kosong");
            return;
        }

        List<Tachievement> list = repo.read();
        boolean isNewPlayer = true;
        for (Tachievement item : list) {
            if (username.equals(item.getUsername())) {
                isNewPlayer = false;
                break;
            }
        }

        if (isNewPlayer) {
            repo.insert(new Tachievement(username, 0, 0, 0));
            loadTable();
        }

        frame.showPage("GAME");
    }

    @Override
    public void onSettingClicked() {
        frame.showPage("SETTING");
    }

    @Override
    public void onExitClicked() {
        System.exit(0);
    }

    @Override
    public void onMouseClicked(String username) {
        view.setUsernameText(username);
    }
}
