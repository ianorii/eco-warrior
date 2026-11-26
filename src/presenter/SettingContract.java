/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SettingContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak komunikasi MVP untuk halaman Pengaturan (Setting),
             mendefinisikan interface View dan Presenter.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

public interface SettingContract {

    /**
     * Kontrak View halaman pengaturan yang wajib diimplementasikan oleh UI (SettingPanel).
     */
    interface View {
        void setPresenter(Presenter presenter);
    }

    /**
     * Kontrak Presenter halaman pengaturan yang menangani logika pengaturan.
     */
    interface Presenter {
        // Kontrak aksi presenter halaman pengaturan (siap diperluas sesuai kebutuhan)
    }
}
