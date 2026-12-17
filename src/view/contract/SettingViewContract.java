/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SettingViewContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak View halaman Pengaturan (Setting) yang wajib diimplementasikan oleh SettingPanel.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view.contract;

import presenter.contract.SettingPresenterContract;

/**
 * Kontrak View halaman pengaturan.
 */
public interface SettingViewContract {
    void setPresenter(SettingPresenterContract presenter);
    void renderSettings(int masterVol, int bgmVol, int sfxVol,
                        boolean bgmOn, boolean sfxOn, boolean showFps);
    void showStatusMessage(String message);
}
