/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : CharacterGuidePresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Presenter untuk menangani interaksi dan navigasi pada halaman
             Penjelasan Karakter (CharacterGuidePanel).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import presenter.contract.CharacterGuidePresenterContract;
import presenter.contract.PageNavigator;
import view.contract.CharacterGuideViewContract;

/**
 * Presenter halaman Penjelasan Karakter sesuai arsitektur MVP.
 */
public class CharacterGuidePresenter implements CharacterGuidePresenterContract {
    private final CharacterGuideViewContract view;
    private final PageNavigator navigator;

    public CharacterGuidePresenter(CharacterGuideViewContract view, PageNavigator navigator) {
        this.view = view;
        this.navigator = navigator;
        if (view != null) {
            view.setPresenter(this);
        }
    }

    @Override
    public void onCharacterSelected(int index) {
        if (view != null && index >= 0) {
            view.selectCharacter(index);
        }
    }

    @Override
    public void onCloseClicked() {
        if (navigator != null) {
            navigator.showPage("SETTING");
        }
    }

    @Override
    public void onInfoClicked() {
        if (navigator != null) {
            navigator.showPage("CREDITS");
        }
    }
}
