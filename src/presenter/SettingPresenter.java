/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SettingPresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk menangani logika pada halaman
             pengaturan (setting)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

/**
 * Presenter halaman pengaturan (Setting) yang mengelola logika dan interaksi
 * pada layar pengaturan aplikasi.
 */
public class SettingPresenter implements SettingContract.Presenter {
    private SettingContract.View view;  // Kontrak view pengaturan yang ditangani

    /**
     * Constructor : menghubungkan presenter dengan kontrak view pengaturan.
     *
     * @param view kontrak view pengaturan yang akan dikendalikan
     */
    public SettingPresenter(SettingContract.View view) {
        this.view = view;

        // Set presenter pada view agar view dapat memanggil method presenter
        if (view != null) {
            view.setPresenter(this);
        }
    }
}
