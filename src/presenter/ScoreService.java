/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : ScoreService.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Layanan perhitungan skor permainan RTS berdasarkan poin per detik
             bertahan hidup, bonus membunuh musuh, dan bonus menyembuhkan domba.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.GameConfig;
import model.GameState;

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
}
