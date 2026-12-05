/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Main.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Entry point program Eco Warrior, menginisialisasi database,
             view, dan presenter.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

import model.Database;
import model.TachievementDAO;
import model.TiledMap;
import presenter.GamePresenter;
import presenter.MenuPresenter;
import view.GamePanel;
import view.MainFrame;
import view.MenuPanel;
import view.SettingPanel;

import java.sql.SQLException;

/**
 * Class utama (entry point) aplikasi Eco Warrior.
 * Bertugas menginisialisasi koneksi database, DAO, model peta, seluruh panel view,
 * serta menghubungkannya melalui presenter sesuai arsitektur MVP.
 */
public class Main {
    /**
     * Titik masuk utama program Java.
     *
     * @param args argumen baris perintah (tidak digunakan)
     */
    public static void main(String[] args) {
        // Membuka koneksi database; hentikan aplikasi jika koneksi gagal
        Database db;
        try {
            db = new Database();
        } catch (SQLException e) {
            System.err.println("ERROR : " + e.getMessage());
            e.printStackTrace();
            return;
        }

        // Inisialisasi DAO achievement dan model peta permainan
        TachievementDAO dao = new TachievementDAO(db);
        TiledMap tiledMap = new TiledMap();

        // Inisialisasi panel-panel tampilan (Menu, Setting, dan Game)
        MenuPanel menu = new MenuPanel();
        SettingPanel setting = new SettingPanel();
        GamePanel game = new GamePanel(tiledMap);

        // Mendaftarkan seluruh halaman ke frame utama berbasis CardLayout
        MainFrame mainFrame = new MainFrame();
        mainFrame.addPage(menu, "MENU");
        mainFrame.addPage(setting, "SETTING");
        mainFrame.addPage(game, "GAME");

        // Menghubungkan View dengan Presenter masing-masing dan memuat data tabel skor
        MenuPresenter menuPresenter = new MenuPresenter(mainFrame, menu, dao);
        menuPresenter.loadTable();

        new GamePresenter(game, tiledMap);

        // Menampilkan halaman menu awal lalu memunculkan jendela aplikasi
        mainFrame.showPage("MENU");
        mainFrame.setVisible(true);
    }
}
