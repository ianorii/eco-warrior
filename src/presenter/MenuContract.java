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

public interface MenuContract {

    /**
     * Kontrak View halaman menu yang wajib diimplementasikan oleh UI (MenuPanel).
     */
    interface View {
        void setPresenter(Presenter presenter);
        void setTable(Object[] cols, List<Tachievement> list);
        void setUsernameText(String username);
    }

    /**
     * Kontrak Presenter halaman menu yang menangani logika bisnis & navigasi.
     */
    interface Presenter {
        void loadTable();
        void onPlayClicked(String username);
        void onSettingClicked();
        void onExitClicked();
        void onMouseClicked(String username);
    }
}
