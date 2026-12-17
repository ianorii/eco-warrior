/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MenuPresenterContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak Presenter halaman Menu utama.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter.contract;

/**
 * Kontrak Presenter halaman menu yang menangani logika bisnis dan navigasi.
 */
public interface MenuPresenterContract {
    void loadTable();
    void onViewShown();
    void onPlayClicked(String username);
    void onSettingClicked();
    void onExitClicked();
    void onMouseClicked(String username);
}
