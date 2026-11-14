import model.Database;
import model.Tachievement;
import model.TachievementDAO;
import presenter.AchievementPresenter;
import view.MainPanel;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Main {
    public static void main(String[] args) {
        Database db;
        try {
            // Membuat koneksi dengan database
            db = new Database();
        } catch (SQLException e) {
            System.err.println("ERROR : " + e.getMessage());
            e.printStackTrace();
            return; // Hentikan program jika ada masalah pada koneksi database
        }

        TachievementDAO conn = new TachievementDAO(db);
        Tachievement a = new Tachievement("rian", 0, 1, 1);

        MainPanel view = new MainPanel();
        AchievementPresenter presenter = new AchievementPresenter(view, conn);

        presenter.loadTable();
    }
}
