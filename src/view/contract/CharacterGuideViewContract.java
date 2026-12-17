/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CharacterGuideViewContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak View halaman Penjelasan Karakter (CharacterGuidePanel).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view.contract;

import presenter.contract.CharacterGuidePresenterContract;

/**
 * Kontrak View halaman penjelasan karakter.
 */
public interface CharacterGuideViewContract {
    void setPresenter(CharacterGuidePresenterContract presenter);
    void selectCharacter(int index);
}
