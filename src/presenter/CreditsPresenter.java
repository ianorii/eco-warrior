/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : CreditsPresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Presenter untuk menangani navigasi pada halaman Kredit (CreditsPanel).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import presenter.contract.CreditsPresenterContract;
import presenter.contract.PageNavigator;
import view.contract.CreditsViewContract;

/**
 * Presenter halaman Kredit sesuai arsitektur MVP.
 */
public class CreditsPresenter implements CreditsPresenterContract {
    private final CreditsViewContract view;
    private final PageNavigator navigator;

    public CreditsPresenter(CreditsViewContract view, PageNavigator navigator) {
        this.view = view;
        this.navigator = navigator;
        if (view != null) {
            view.setPresenter(this);
        }
    }

    @Override
    public void onCloseClicked() {
        if (navigator != null) {
            navigator.showPage("CHARACTERS");
        }
    }
}
