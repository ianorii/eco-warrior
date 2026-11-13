import model.Tachievement;
import repository.TachievementRepositories;
import database.Database;

import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        try {
            Database db = new Database();
            db.getConnection();
            Tachievement a = new Tachievement("rian", 0, 1, 1);
            TachievementRepositories conn = new TachievementRepositories(db);
    
            conn.insertTachievement(a);
        } catch (SQLException e) {
            System.err.println("ERROR : " + e.getMessage());
            e.printStackTrace();
        }
    }
}
