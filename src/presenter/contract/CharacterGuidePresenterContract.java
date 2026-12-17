/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CharacterGuidePresenterContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak Presenter halaman Penjelasan Karakter (CharacterGuidePresenter).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter.contract;

/**
 * Kontrak Presenter halaman penjelasan karakter.
 */
public interface CharacterGuidePresenterContract {
    void onCharacterSelected(int index);
    void onCloseClicked();
    void onInfoClicked();
}
