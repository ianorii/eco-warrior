package presenter;

import java.util.List;

import model.Tachievement;
import model.TachievementDAO;
import view.MainPanel;

public class AchievementPresenter {
    private MainPanel view;
    private TachievementDAO repo;

    // Constructor
    public AchievementPresenter(MainPanel view, TachievementDAO repo) {
        this.view = view;
        this.repo = repo;

        // Set presenter pada view
        view.setPresenter(this);
    }

    // Method untuk menampilkan table dari view
    public void loadTable() {
        Object[] cols = {"username", "destroyer", "fire", "achievement"};
        view.setTable(cols, repo.read());
    }

    // Method ketika play di-klik
    public void onPlayClicked(String username) {
        if(username.isEmpty()) {
            // Jika username kosong
            System.err.println("ERROR : username tidak boleh kosong");
            return;
        }

        List<Tachievement> list = repo.read();
        
        // Cek username pada database
        boolean flag = true;
        int i = 0;
        while (i < list.size() && flag) {
            if(username.equals(list.get(i).getUsername())) {
                flag = false;
            }
            i++;
        }

        if(flag) {
            /*
            Jika username tidak ada
            instansiasi Tachivement ke dalam database
            */
            repo.insert(new Tachievement(username, 0, 0, 0));
            loadTable();
        }
    }

    // Method ketika settings di-klik
    public void onSettingClicked() {
        // TODO : navigasi ke JFrame settings
    }

    // Method ketika exit di-klik
    public void onExitClicked() {
        System.exit(0);
    }
}
