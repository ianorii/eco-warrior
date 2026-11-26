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
import model.TiledMap;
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
        TiledMap getModel();
        Character getCharacter();
        List<Character> getNpcs();
        List<VisualEffect> getEffects();
    }
}
