/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak komunikasi MVP untuk halaman permainan (Gameplay),
             mendefinisikan interface View dan Presenter agar rendering dan
             logika permainan sepenuhnya terpisah.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import java.util.List;

import model.Character;
import model.Sheep;
import model.SpawnButtonState;
import model.TiledMap;
import model.Unit;
import model.VisualEffect;

public interface GameContract {

    /**
     * Kontrak View permainan yang menerima pembaruan render dari Presenter.
     */
    interface View {
        void setPresenter(Presenter presenter);
        void refresh();
    }

    /**
     * Kontrak Presenter permainan yang menangani input dan menyediakan state untuk dirender View.
     */
    interface Presenter {
        void handleKeyPressed(int keyCode);
        void handleKeyReleased(int keyCode);
        void handleMouseClicked(int mouseX, int mouseY);
        void handleTileTap(int tileCol, int tileRow);
        void onViewShown();
        void restartGame();
        void togglePause();
        void resumeGame();
        boolean onSpawnWarriorClicked();
        boolean onSpawnMonkClicked();

        TiledMap getModel();
        Character getCharacter();
        List<Character> getNpcs();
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
    }
}
