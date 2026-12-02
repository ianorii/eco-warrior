/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak MVP antara halaman permainan (GamePanel) dan GamePresenter.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Sheep;
import model.SpawnButtonState;
import model.TiledMap;
import model.Unit;
import model.UnitRole;
import model.VisualEffect;

import java.util.List;

public interface GameContract {

    interface View {
        void setPresenter(Presenter presenter);
        void refresh();
    }

    interface Presenter {
        void handleKeyPressed(int keyCode);
        void handleTileTap(int tileCol, int tileRow);
        void onViewShown();
        void restartGame();
        void togglePause();
        void resumeGame();
        boolean onSpawnWarriorClicked();
        boolean onSpawnMonkClicked();
        boolean canDropPlayerAt(UnitRole role, int tileCol, int tileRow);
        boolean onSpawnPlayerAtTile(UnitRole role, int tileCol, int tileRow);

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
        SpawnButtonState getWarriorSpawnState();
        SpawnButtonState getMonkSpawnState();
        boolean isPaused();
        boolean isGameOver();
        String getGameOverReason();
    }
}
