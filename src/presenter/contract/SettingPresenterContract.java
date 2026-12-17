/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SettingPresenterContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak Presenter halaman Pengaturan (Setting).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter.contract;

/**
 * Kontrak Presenter halaman pengaturan.
 */
public interface SettingPresenterContract {
    void onViewShown();
    void onMasterVolumeChanged(int value);
    void onBgmVolumeChanged(int value);
    void onSfxVolumeChanged(int value);
    void onToggleBgm();
    void onToggleSfx();
    void onToggleShowFps();
    void onResetScoresClicked();
    void onCharactersClicked();
    void onBackClicked();
}
