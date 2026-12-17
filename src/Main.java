/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : Main.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Entry point program Eco Island, menginisialisasi database,
             view, dan presenter.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

/**
 * Saya Muhammad Rian Anugrah dengan NIM 2507241 mengerjakan Tugas Masa Depan pada Mata Kuliah 
 * Desain dan Pemrograman Berorientasi Objek (DPBO) untuk keberkahan-Nya maka saya tidak melakukan 
 * kecurangan seperti yang telah dispesifikasikan. Aamiin
 */

import model.Database;
import model.GameSettings;
import model.PlayerSession;
import model.TachievementDAO;
import model.TiledMap;
import presenter.CharacterGuidePresenter;
import presenter.CreditsPresenter;
import presenter.GamePresenter;
import presenter.MenuPresenter;
import presenter.SettingPresenter;
import presenter.SoundManager;
import view.CharacterGuidePanel;
import view.CreditsPanel;
import view.GamePanel;
import view.MainFrame;
import view.MenuPanel;
import view.SettingPanel;

import java.sql.SQLException;

/**
 * Class utama (entry point) aplikasi Eco Island.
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
        // Membuka koneksi database; jika gagal, game tetap berjalan dalam mode offline
        Database db = null;
        try {
            db = new Database();
        } catch (SQLException e) {
            System.err.println("WARNING : Koneksi database gagal, berjalan dalam mode offline (" + e.getMessage() + ")");
        }

        // Instansiasi DAO achievement, settings persisten, sesi pemain, dan model peta permainan
        TachievementDAO dao = new TachievementDAO(db);
        GameSettings settings = new GameSettings();
        PlayerSession session = new PlayerSession();
        TiledMap tiledMap = new TiledMap();
        SoundManager menuSoundManager = new SoundManager();
        menuSoundManager.applySettings(settings);

        // Instansiasi panel-panel tampilan (Menu, Setting, Character Guide, dan Game)
        MenuPanel menu = new MenuPanel();
        SettingPanel setting = new SettingPanel();
        GamePanel game = new GamePanel(tiledMap);

        // Mendaftarkan seluruh halaman ke frame utama berbasis CardLayout
        MainFrame mainFrame = new MainFrame();
        CharacterGuidePanel characterGuide = new CharacterGuidePanel();
        CreditsPanel creditsPanel = new CreditsPanel();
        mainFrame.addPage(menu, "MENU");
        mainFrame.addPage(setting, "SETTING");
        mainFrame.addPage(characterGuide, "CHARACTERS");
        mainFrame.addPage(creditsPanel, "CREDITS");
        mainFrame.addPage(game, "GAME");

        // Menghubungkan View dengan Presenter masing-masing dan memuat data tabel skor
        MenuPresenter menuPresenter = new MenuPresenter(mainFrame, menu, dao, session, menuSoundManager);
        menuPresenter.loadTable();

        // Menginisialisasi dan menghubungkan Presenter untuk halaman Setting, Panduan Karakter, Kredit, dan Game
        new SettingPresenter(setting, mainFrame, settings, menuSoundManager);
        new CharacterGuidePresenter(characterGuide, mainFrame);
        new CreditsPresenter(creditsPanel, mainFrame);
        new GamePresenter(game, tiledMap, mainFrame, dao, session, settings);

        // Menampilkan halaman menu awal lalu memunculkan jendela aplikasi
        mainFrame.showPage("MENU");
        mainFrame.setVisible(true);
        menuSoundManager.startBgm();
    }
}
