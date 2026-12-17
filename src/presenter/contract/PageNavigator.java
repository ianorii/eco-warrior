/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : PageNavigator.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak antarmuka navigasi antarhalaman agar Presenter dapat
             berpindah layar tanpa bergantung langsung pada implementasi Frame/Swing.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter.contract;

/**
 * Kontrak navigasi antarhalaman aplikasi sehingga Presenter dapat meminta
 * perpindahan tampilan tanpa ketergantungan langsung pada Swing Frame.
 */
public interface PageNavigator {
    /**
     * Menampilkan halaman berdasarkan nama kartu/rute yang terdaftar.
     *
     * @param name nama halaman tujuan (misal: "MENU", "GAME", "SETTING")
     */
    void showPage(String name);
}
