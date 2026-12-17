/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : ScoreService.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Layanan perhitungan skor permainan RTS berdasarkan poin per detik
             bertahan hidup, bonus membunuh musuh, dan bonus menyembuhkan domba.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.GameConfig;
import model.GameState;
import model.Tachievement;
import presenter.contract.AchievementRepository;

import java.util.Optional;

/**
 * Layanan perhitungan skor permainan RTS mencakup skor bertahan hidup per detik,
 * bonus eliminasi unit musuh, serta bonus penyembuhan domba oleh Monk.
 */
public class ScoreService {

    /**
     * Memperbarui skor bertahan hidup sesuai interval 1 detik selama permainan berjalan.
     *
     * @param state   state permainan aktif
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    public void updateSurvivalScore(GameState state, int deltaMs) {
        if (state == null || !state.isRunning() || deltaMs <= 0) {
            return;
        }

        int pointsPerSecond = GameConfig.getInt("rts.score.perSecond", 10);
        state.addElapsedTimeMs(deltaMs);
        // Akumulasi sisa milidetik agar penambahan poin terjadi tepat setiap 1000 ms
        int remainder = state.getSurvivalTickRemainderMs() + deltaMs;
        while (remainder >= 1000) {
            remainder -= 1000;
            state.addScore(pointsPerSecond);
        }
        state.setSurvivalTickRemainderMs(remainder);
    }

    /**
     * Menambahkan poin bonus dan counter kill saat unit musuh berhasil dibunuh.
     *
     * @param state state permainan aktif
     */
    public void onEnemyKilled(GameState state) {
        if (state == null || !state.isRunning()) return;
        state.incrementKills();
        state.addScore(GameConfig.getInt("rts.score.perKill", 50));
    }

    /**
     * Menambahkan poin bonus dan counter heal saat domba terbakar berhasil disembuhkan Monk.
     *
     * @param state state permainan aktif
     */
    public void onSheepHealed(GameState state) {
        if (state == null || !state.isRunning()) return;
        state.incrementHeals();
        state.addScore(GameConfig.getInt("rts.score.perHeal", 30));
    }

    /**
     * Menghitung nilai Achievement sesi berdasarkan jumlah domba dipadamkan (Fire),
     * jumlah lawan dikalahkan (Destroyer), serta bonus milestone seimbang.
     *
     * @param fire      jumlah domba yang berhasil dipadamkan
     * @param destroyer jumlah musuh yang berhasil dikalahkan
     * @return nilai achievement sesi
     */
    public int calculateAchievement(int fire, int destroyer) {
        int safeFire = Math.max(0, fire);
        int safeDestroyer = Math.max(0, destroyer);
        int bonus = (safeFire >= 5 && safeDestroyer >= 5) ? 100 : 0;
        return (safeFire * 50) + (safeDestroyer * 30) + bonus;
    }

    /**
     * Menyimpan akumulasi Fire, Destroyer, dan Achievement pemain ke database saat Game Over.
     * Aman jika koneksi database tidak tersedia.
     *
     * @param repo      repositori achievement
     * @param username  username pemain aktif
     * @param fire      fire sesi ini
     * @param destroyer destroyer sesi ini
     */
    public void saveSessionAchievement(AchievementRepository repo, String username, int fire, int destroyer) {
        if (repo == null || username == null || username.trim().isEmpty()) {
            return;
        }
        String cleanUser = username.trim();
        int sessionAchievement = calculateAchievement(fire, destroyer);
        Optional<Tachievement> existing = repo.readByUsername(cleanUser);
        if (existing.isPresent()) {
            Tachievement prev = existing.get();
            Tachievement updated = new Tachievement(
                cleanUser,
                prev.getDestroyer() + Math.max(0, destroyer),
                prev.getFire() + Math.max(0, fire),
                prev.getAchievement() + sessionAchievement
            );
            repo.update(cleanUser, updated);
        } else {
            repo.insert(new Tachievement(cleanUser, Math.max(0, destroyer), Math.max(0, fire), sessionAchievement));
        }
    }
}
