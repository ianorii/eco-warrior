/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : SettingPresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk menangani logika pada halaman
             pengaturan (setting)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.GameSettings;
import presenter.contract.SettingPresenterContract;
import view.contract.SettingViewContract;

/**
 * Presenter halaman pengaturan (Setting) yang mengelola logika dan interaksi
 * pada layar pengaturan aplikasi, tersinkronisasi dengan {@link GameSettings}.
 */
public class SettingPresenter implements SettingPresenterContract {
    private final SettingViewContract view;
    private final PageNavigator navigator;
    private final GameSettings settings;
    private final AchievementRepository achievementRepo;
    private final SoundManager soundManager;

    public SettingPresenter(SettingViewContract view) {
        this(view, null, new GameSettings(), null, null);
    }

    public SettingPresenter(SettingViewContract view, PageNavigator navigator,
                            GameSettings settings, AchievementRepository achievementRepo) {
        this(view, navigator, settings, achievementRepo, null);
    }

    public SettingPresenter(SettingViewContract view, PageNavigator navigator,
                            GameSettings settings, AchievementRepository achievementRepo,
                            SoundManager soundManager) {
        this.view = view;
        this.navigator = navigator;
        this.settings = (settings != null) ? settings : new GameSettings();
        this.achievementRepo = achievementRepo;
        this.soundManager = (soundManager != null) ? soundManager : new SoundManager();

        if (view != null) {
            view.setPresenter(this);
        }
        syncView();
    }

    @Override
    public void onViewShown() {
        syncView();
        soundManager.applySettings(settings);
        soundManager.startBgm();
        if (view != null) {
            view.showStatusMessage("");
        }
    }

    @Override
    public void onMasterVolumeChanged(int value) {
        settings.setMasterVolume(value);
        soundManager.applySettings(settings);
        syncView();
    }

    @Override
    public void onBgmVolumeChanged(int value) {
        settings.setBgmVolume(value);
        soundManager.applySettings(settings);
        syncView();
    }

    @Override
    public void onSfxVolumeChanged(int value) {
        settings.setSfxVolume(value);
        soundManager.applySettings(settings);
        syncView();
    }

    @Override
    public void onToggleBgm() {
        settings.setBgmEnabled(!settings.isBgmEnabled());
        soundManager.applySettings(settings);
        syncView();
    }

    @Override
    public void onToggleSfx() {
        settings.setSfxEnabled(!settings.isSfxEnabled());
        soundManager.applySettings(settings);
        syncView();
    }

    @Override
    public void onToggleShowFps() {
        settings.setShowFps(!settings.isShowFps());
        syncView();
    }

    @Override
    public void onResetScoresClicked() {
        if (achievementRepo == null) {
            if (view != null) {
                view.showStatusMessage("Database tidak terhubung.");
            }
            return;
        }
        boolean ok = achievementRepo.deleteAll();
        if (view != null) {
            view.showStatusMessage(ok ? "Data skor berhasil direset." : "Gagal mereset data skor.");
        }
    }

    @Override
    public void onCharactersClicked() {
        if (navigator != null) {
            navigator.showPage("CHARACTERS");
        }
    }

    @Override
    public void onBackClicked() {
        if (navigator != null) {
            navigator.showPage("MENU");
        }
    }

    private void syncView() {
        if (view != null) {
            view.renderSettings(
                settings.getMasterVolume(),
                settings.getBgmVolume(),
                settings.getSfxVolume(),
                settings.isBgmEnabled(),
                settings.isSfxEnabled(),
                settings.isShowFps()
            );
        }
    }
}
