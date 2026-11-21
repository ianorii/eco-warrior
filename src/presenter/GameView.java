/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameView.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Interface (port) view halaman permainan. Presenter hanya
             bergantung pada interface ini, bukan pada komponen Swing,
             sehingga logika permainan tidak terikat ke GamePanel.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

public interface GameView {
    enum JenisCursor {
            NORMAL,
            GALI_GROUND,
            SERANG
    }

    /**
     * Menghubungkan presenter dengan view.
     *
     * @param presenter presenter yang mengendalikan view ini
     */
    void setPresenter(GamePresenter presenter);

    /**
     * Meminta view menggambar ulang tampilan.
     * Implementasi Swing cukup memanggil repaint().
     */
    void refresh();

    /**
     * Mengubah jenis kursor yang ditampilkan view.
     *
     * @param jenis jenis kursor yang diinginkan
     */
    void changeCursor(JenisCursor jenis);
}
