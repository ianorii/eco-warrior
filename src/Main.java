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

public class Main {
    public static void main(String[] args) {
        Database db;
        try {
            db = new Database();
        } catch (SQLException e) {
            System.err.println("ERROR : " + e.getMessage());
            e.printStackTrace();
            return;
        }

        TachievementDAO dao = new TachievementDAO(db);
        TiledMap tiledMap = new TiledMap();

        MenuPanel menu = new MenuPanel();
        SettingPanel setting = new SettingPanel();
        GamePanel game = new GamePanel(tiledMap);

        MainFrame mainFrame = new MainFrame();
        mainFrame.addPage(menu, "MENU");
        mainFrame.addPage(setting, "SETTING");
        mainFrame.addPage(game, "GAME");

        MenuPresenter menuPresenter = new MenuPresenter(mainFrame, menu, dao);
        menuPresenter.loadTable();

        new GamePresenter(game, tiledMap);

        mainFrame.showPage("MENU");
        mainFrame.setVisible(true);
    }
}
