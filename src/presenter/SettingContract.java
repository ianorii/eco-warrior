/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SettingContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak komunikasi MVP untuk halaman Pengaturan (Setting),
             mendefinisikan interface View dan Presenter.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

/**
 * Kontrak MVP untuk halaman Pengaturan (Setting) yang memisahkan tanggung jawab
 * tampilan (View) dan logika pengaturan (Presenter).
 */
public interface SettingContract {

    /**
     * Kontrak View halaman pengaturan yang wajib diimplementasikan oleh UI (SettingPanel).
     */
    interface View {
        /**
         * Menghubungkan instance presenter ke komponen view pengaturan.
         *
         * @param presenter presenter halaman pengaturan
         */
        void setPresenter(Presenter presenter);

        /**
         * Memperbarui seluruh kontrol pengaturan di UI sesuai nilai terbaru.
         */
        void renderSettings(int masterVol, int bgmVol, int sfxVol,
                            boolean bgmOn, boolean sfxOn, boolean showFps);

        /**
         * Menampilkan pesan status singkat di halaman pengaturan.
         */
        void showStatusMessage(String message);
    }

    /**
     * Kontrak Presenter halaman pengaturan yang menangani logika pengaturan.
     */
    interface Presenter {
        void onViewShown();
        void onMasterVolumeChanged(int value);
        void onBgmVolumeChanged(int value);
        void onSfxVolumeChanged(int value);
        void onToggleBgm();
        void onToggleSfx();
        void onToggleShowFps();
        void onResetScoresClicked();
        void onBackClicked();
    }
}
