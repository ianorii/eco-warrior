/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameContract.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Kontrak MVP antara halaman permainan (GamePanel) dan GamePresenter.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Sheep;
import model.SpawnButtonState;
import model.TiledMap;
import model.Unit;
import model.UnitRole;
import model.VisualEffect;

import java.util.List;

/**
 * Kontrak MVP antara halaman permainan (GamePanel) dan {@link GamePresenter}.
 */
public interface GameContract {

    /**
     * Kontrak View halaman permainan yang bertugas me-render ulang state game ke layar.
     */
    interface View {
        /**
         * Menghubungkan instance presenter ke view permainan.
         *
         * @param presenter presenter halaman permainan
         */
        void setPresenter(Presenter presenter);

        /**
         * Meminta view melakukan render ulang (repaint) sesuai state terbaru.
         */
        void refresh();
    }

    /**
     * Kontrak Presenter halaman permainan yang menangani input pemain, siklus permainan,
     * spawn unit, dan penyediaan data state untuk dirender oleh View.
     */
    interface Presenter {
        /**
         * Menangani penekanan tombol keyboard (jeda atau pintasan spawn unit).
         *
         * @param keyCode kode tombol dari {@link java.awt.event.KeyEvent}
         */
        void handleKeyPressed(int keyCode);

        /**
         * Menangani klik/tap pemain pada koordinat tile peta tertentu.
         *
         * @param tileCol indeks kolom tile
         * @param tileRow indeks baris tile
         */
        void handleTileTap(int tileCol, int tileRow);

        /**
         * Dipanggil saat halaman permainan pertama kali tampil untuk memulai sesi aktif.
         */
        void onViewShown();

        /**
         * Dipanggil saat halaman permainan tidak lagi tampil di layar.
         */
        void onViewHidden();

        /**
         * Mengulang permainan dari awal dengan mereset state, efek, dan entitas awal.
         */
        void restartGame();

        /**
         * Mengubah status jeda permainan antara PAUSED dan RUNNING.
         */
        void togglePause();

        /**
         * Melanjutkan permainan jika saat ini sedang dijeda.
         */
        void resumeGame();

        /**
         * Memproses permintaan spawn manual unit Warrior di zona Pemukiman.
         *
         * @return true jika unit Warrior berhasil di-spawn
         */
        boolean onSpawnWarriorClicked();

        /**
         * Memproses permintaan spawn manual unit Monk di zona Pemukiman.
         *
         * @return true jika unit Monk berhasil di-spawn
         */
        boolean onSpawnMonkClicked();

        /**
         * Memeriksa apakah unit Player dengan peran tertentu valid ditempatkan pada tile target.
         *
         * @param role    peran unit Player
         * @param tileCol indeks kolom tile
         * @param tileRow indeks baris tile
         * @return true jika tile valid untuk drop spawn
         */
        boolean canDropPlayerAt(UnitRole role, int tileCol, int tileRow);

        /**
         * Menempatkan unit Player hasil drag-and-drop tepat pada koordinat tile yang dipilih.
         *
         * @param role    peran unit Player
         * @param tileCol indeks kolom tile
         * @param tileRow indeks baris tile
         * @return true jika unit berhasil di-spawn di tile tersebut
         */
        boolean onSpawnPlayerAtTile(UnitRole role, int tileCol, int tileRow);

        /**
         * Memeriksa secara read-only apakah tile target berisi objek interaktif (domba Burning atau unit Musuh).
         *
         * @param tileCol indeks kolom tile
         * @param tileRow indeks baris tile
         * @return true jika tile berisi target valid untuk perintah tap
         */
        boolean isTappableTile(int tileCol, int tileRow);

        /**
         * Mengambil model peta tile yang digunakan dalam sesi permainan.
         *
         * @return objek {@link TiledMap}
         */
        TiledMap getModel();

        /**
         * Mengambil daftar efek visual aktif saat ini.
         *
         * @return list {@link VisualEffect}
         */
        List<VisualEffect> getEffects();

        /**
         * Mengambil daftar unit yang ada di arena (read-only).
         *
         * @return list {@link Unit}
         */
        List<Unit> getUnits();

        /**
         * Mengambil daftar domba yang ada di arena (read-only).
         *
         * @return list {@link Sheep}
         */
        List<Sheep> getSheep();

        /**
         * Mengambil skor pemain saat ini.
         *
         * @return skor integer saat ini
         */
        int getScore();

        /**
         * Mengambil jumlah domba aktif (belum hilang).
         *
         * @return jumlah domba aktif
         */
        int getActiveSheepCount();

        /**
         * Mengambil jumlah domba yang sedang berstatus terbakar (Burning).
         *
         * @return jumlah domba terbakar
         */
        int getBurningSheepCount();

        /**
         * Mengambil jumlah unit musuh yang masih hidup.
         *
         * @return jumlah unit musuh aktif
         */
        int getEnemyCount();

        /**
         * Mengambil jumlah unit Player yang masih hidup.
         *
         * @return jumlah unit Player aktif
         */
        int getPlayerUnitCount();

        /**
         * Mengambil batas maksimum unit Player yang dapat aktif bersamaan.
         *
         * @return kapasitas maksimal unit Player
         */
        int getPlayerMaxCount();

        /**
         * Mengambil nomor wave musuh yang sedang berlangsung (dimulai dari 1).
         *
         * @return nomor wave aktif
         */
        int getCurrentWave();

        /**
         * Mengambil rasio progres waktu menuju wave berikutnya (0.0 - 1.0).
         *
         * @return progres wave saat ini
         */
        float getWaveProgress();

        /**
         * Memeriksa apakah banner notifikasi wave baru sedang aktif ditampilkan.
         *
         * @return true jika banner wave masih dalam durasi tampil
         */
        boolean isWaveBannerActive();

        /**
         * Mengambil status cooldown dan ketersediaan tombol spawn Warrior.
         *
         * @return objek {@link SpawnButtonState} untuk Warrior
         */
        SpawnButtonState getWarriorSpawnState();

        /**
         * Mengambil status cooldown dan ketersediaan tombol spawn Monk.
         *
         * @return objek {@link SpawnButtonState} untuk Monk
         */
        SpawnButtonState getMonkSpawnState();

        /**
         * Memeriksa apakah permainan sedang dalam status dijeda.
         *
         * @return true jika permainan dijeda dan belum Game Over
         */
        boolean isPaused();

        /**
         * Memeriksa apakah permainan sudah berakhir (Game Over).
         *
         * @return true jika status permainan adalah GAME_OVER
         */
        boolean isGameOver();

        /**
         * Mengambil pesan alasan berakhirnya permainan.
         *
         * @return teks alasan Game Over
         */
        String getGameOverReason();

        /**
         * Kembali ke layar Menu utama dari layar Game (Pause atau Game Over).
         */
        void onBackToMenuClicked();

        /**
         * Mengubah volume master audio dari Pause Menu.
         *
         * @param volume nilai volume 0..100
         */
        void onMasterVolumeChanged(int volume);

        /**
         * Mengaktifkan/mematikan BGM dari Pause Menu.
         */
        void onToggleBgmClicked();

        int getMasterVolume();
        boolean isBgmEnabled();
        boolean isShowFps();
        int getFireCount();
        int getDestroyerCount();
        int getSessionAchievement();
    }
}
