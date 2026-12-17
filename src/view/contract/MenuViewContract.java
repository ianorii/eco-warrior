/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MenuViewContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak View halaman Menu utama yang wajib diimplementasikan oleh MenuPanel.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view.contract;

import model.Tachievement;
import presenter.contract.MenuPresenterContract;

import java.util.List;

/**
 * Kontrak View halaman Menu utama.
 */
public interface MenuViewContract {
    void setPresenter(MenuPresenterContract presenter);
    void setTable(Object[] cols, List<Tachievement> list);
    void setUsernameText(String username);
}
