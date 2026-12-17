/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CreditsViewContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak View halaman Kredit (CreditsPanel).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view.contract;

import presenter.contract.CreditsPresenterContract;

/**
 * Kontrak View halaman kredit.
 */
public interface CreditsViewContract {
    void setPresenter(CreditsPresenterContract presenter);
}
