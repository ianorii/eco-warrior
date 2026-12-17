/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePresenterContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak Presenter halaman Permainan (GamePresenter).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter.contract;

import model.Sheep;
import model.SpawnButtonState;
import model.TiledMap;
import model.Unit;
import model.UnitRole;
import model.VisualEffect;

import java.util.List;

/**
 * Kontrak Presenter halaman permainan yang menangani input pemain, siklus permainan,
 * spawn unit, dan penyediaan data state untuk dirender oleh View.
 */
public interface GamePresenterContract {
    void handleKeyPressed(int keyCode);
    void handleTileTap(int tileCol, int tileRow);
    void onViewShown();
    void onViewHidden();
    void restartGame();
    void togglePause();
    void resumeGame();
    boolean onSpawnWarriorClicked();
    boolean onSpawnMonkClicked();
    boolean canDropPlayerAt(UnitRole role, int tileCol, int tileRow);
    boolean onSpawnPlayerAtTile(UnitRole role, int tileCol, int tileRow);
    boolean isTappableTile(int tileCol, int tileRow);
    TiledMap getModel();
    List<VisualEffect> getEffects();
    List<Unit> getUnits();
    List<Sheep> getSheep();
    int getScore();
    int getActiveSheepCount();
    int getBurningSheepCount();
    int getEnemyCount();
    int getPlayerUnitCount();
    int getPlayerMaxCount();
    int getCurrentWave();
    float getWaveProgress();
    boolean isWaveBannerActive();
    SpawnButtonState getWarriorSpawnState();
    SpawnButtonState getMonkSpawnState();
    boolean isPaused();
    boolean isGameOver();
    String getGameOverReason();
    void onBackToMenuClicked();
    void onMasterVolumeChanged(int volume);
    void onToggleBgmClicked();
    int getMasterVolume();
    boolean isBgmEnabled();
    boolean isShowFps();
    int getFireCount();
    int getDestroyerCount();
    int getSessionAchievement();
}
