/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameViewContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak View halaman Permainan yang wajib diimplementasikan oleh GamePanel.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view.contract;

import presenter.contract.GamePresenterContract;

/**
 * Kontrak View halaman permainan yang bertugas me-render ulang state game ke layar.
 */
public interface GameViewContract {
    void setPresenter(GamePresenterContract presenter);
    void refresh();
}
