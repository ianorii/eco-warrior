/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SettingPresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk menangani logika pada halaman
             pengaturan (setting)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import view.SettingPanel;   // View halaman pengaturan yang dikendalikan presenter ini

public class SettingPresenter {
    private SettingPanel view;  // View pengaturan yang ditangani

    /**
     * Constructor : menghubungkan presenter dengan view pengaturan.
     *
     * @param view panel pengaturan yang akan dikendalikan
     */
    public SettingPresenter(SettingPanel view) {
        this.view = view;

        // Set presenter pada view agar view dapat memanggil method presenter
        view.setPresenter(this);
    }
}
