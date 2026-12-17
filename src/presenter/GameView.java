/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameView.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Interface (port) view halaman permainan yang mewarisi kontrak
             GameContract.View agar GamePresenter tidak terikat ke Swing.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import view.contract.GameViewContract;

/**
 * Port antarmuka View untuk halaman permainan yang mewarisi {@link GameViewContract}
 * agar Presenter tetap independen dari implementasi UI Swing.
 */
public interface GameView extends GameViewContract {
}
