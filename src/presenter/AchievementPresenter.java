package presenter;

import java.util.List;

import model.Tachievement;
import repository.TachievementRepositories;
import view.AchievementTable;

public class AchievementPresenter {
    private AchievementTable view;
    private TachievementRepositories repo;

    // constructor
    public AchievementPresenter(AchievementTable view, TachievementRepositories repo) {
        this.view = view;
        this.repo = repo;

        // set presenter pada view
        view.setPresenter(this);
    }

    // method untuk menampilkan table dari view
    public void loadTable() {
        Object[] cols = {"username", "destroyer", "fire", "achievement"};
        view.setTable(cols, repo.read());
    }

    // method ketika play di-klik
    public void onPlayClicked(String username) {
        if(username.isEmpty()) {
            // jika username kosong
            System.err.println("ERROR : username tidak boleh kosong");
            return;
        }

        List<Tachievement> list = repo.read();
        
        // cek username pada database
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
            jika username tidak ada
            instansiasi Tachivement ke dalam database
            */
            repo.insert(new Tachievement(username, 0, 0, 0));
            loadTable();
        }
    }

    // method ketika settings di-klik
    public void onSettingClicked() {
        // TODO : navigasi ke JFrame settings
    }

    // method ketika exit di-klik
    public void onExitClicked() {
        System.exit(0);
    }
}
