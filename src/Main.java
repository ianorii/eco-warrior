/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Main.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Entry point program Eco Warrior, menginisialisasi database,
             view, dan presenter
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

import model.Database;          // Class untuk membuka koneksi ke database MySQL
import model.TachievementDAO;   // DAO untuk operasi CRUD tabel tachievement

import presenter.GamePresenter; // Presenter yang mengatur gameplay dan animasi map
import presenter.MenuPresenter; // Presenter yang mengatur logika halaman menu

import model.Archer;            // Model karakter pemain aktif (Archer)
import model.Monk;              // Model karakter NPC Monk
import model.TiledMap;          // Model peta Tiled (layer, tileset, state sprite)
import model.Warrior;           // Model karakter Warrior (disimpan untuk penggunaan lanjutan)
import view.GamePanel;          // Panel untuk menampilkan arena permainan
import view.MainFrame;          // Frame utama aplikasi
import view.MenuPanel;          // Panel untuk halaman menu utama
import view.SettingPanel;       // Panel untuk halaman pengaturan

import java.sql.SQLException;   // Exception yang dilempar saat koneksi database gagal
import java.util.ArrayList;     // Struktur data list dinamis (disiapkan untuk fitur lanjutan)
import java.util.List;          // Interface List, tipe umum untuk kumpulan data (fitur lanjutan)
import java.util.Optional;      // Wrapper nilai yang mungkin kosong (fitur lanjutan)

public class Main {
    public static void main(String[] args) {
        // Deklarasi objek database di luar try agar bisa dipakai pada kode berikutnya
        Database db;

        // Membuka koneksi ke database berdasarkan config/db.properties
        try {
            db = new Database();
        } catch (SQLException e) {
            // Menampilkan pesan error jika koneksi database gagal
            System.err.println("ERROR : " + e.getMessage());
            e.printStackTrace();

            // Menghentikan program karena database dibutuhkan oleh aplikasi
            return;
        }

        TachievementDAO conn = new TachievementDAO(db);

        TiledMap tiledMap = new TiledMap();

        MenuPanel menu = new MenuPanel();           // Halaman menu utama
        SettingPanel setting = new SettingPanel();  // Halaman pengaturan
        GamePanel game = new GamePanel(tiledMap);   // Halaman permainan

        // Membuat frame utama (judul & ukuran dibaca sendiri dari GameConfig)
        MainFrame mainFrame = new MainFrame();

        // Mendaftarkan halaman ke dalam frame beserta nama halamannya
        mainFrame.addPage(menu, "MENU");
        mainFrame.addPage(setting, "SETTING");
        mainFrame.addPage(game, "GAME");

        // Menyambungkan menu dengan presenter dan menampilkan tabel achievement
        MenuPresenter presenter = new MenuPresenter(mainFrame, menu, conn);
        presenter.loadTable();

        // Menyambungkan game view dengan game presenter; sementara gunakan Archer
        // (Warrior tetap dipertahankan di kode dan hanya tidak ditampilkan sementara)
        // GamePresenter gamePresenter = new GamePresenter(game, tiledMap, new Warrior(320, 260));
        GamePresenter gamePresenter = new GamePresenter(game, tiledMap, new Archer(320, 260));

        // Meng-instance satu NPC Monk statis (tanpa kontrol dan tidak bergerak)
        Monk npcMonk = new Monk(480, 260, true);
        gamePresenter.addNpc(npcMonk);

        // Menampilkan halaman menu sebagai halaman pertama
        mainFrame.showPage("MENU");

        // Sementara langsung menampilkan halaman permainan
        // mainFrame.showPage("GAME");

        // Menampilkan frame utama ke layar
        mainFrame.setVisible(true);
    }
}
