/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SpawnButtonState.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model murni penyimpan state tombol spawn unit Player (Warrior / Monk):
             role unit, durasi cooldown, sisa waktu cooldown, status siap klik,
             serta penanda kilau singkat saat cooldown selesai.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

/**
 * Class model murni penyimpan state satu tombol spawn unit Player (Warrior atau Monk).
 * Mengelola durasi cooldown, sisa waktu cooldown, status kesiapan tombol,
 * serta efek kilau singkat ketika cooldown baru saja selesai.
 */
public class SpawnButtonState {
    /** Durasi kilau indikator siap pakai setelah cooldown berakhir (milidetik). */
    private static final int READY_FLASH_DURATION_MS = 220;

    private final UnitRole role;      // Peran unit yang dipanggil oleh tombol ini
    private int cooldownDurationMs;   // Durasi penuh cooldown spawn (ms)
    private int cooldownRemainingMs;  // Sisa waktu cooldown saat ini (ms)
    private int readyFlashMs;         // Sisa waktu kilau singkat saat baru siap (ms)
    private boolean enabled;          // True jika tombol boleh diklik pemain

    /**
     * Constructor : membuat state tombol spawn baru dalam kondisi siap pakai.
     *
     * @param role               peran unit yang dipicu tombol
     * @param cooldownDurationMs durasi cooldown penuh dalam milidetik
     */
    public SpawnButtonState(UnitRole role, int cooldownDurationMs) {
        this.role = role;
        this.cooldownDurationMs = Math.max(0, cooldownDurationMs);
        this.cooldownRemainingMs = 0;
        this.readyFlashMs = 0;
        this.enabled = true;
    }

    /**
     * Mengatur ulang parameter cooldown tombol dan status awalnya.
     *
     * @param cooldownDurationMs durasi cooldown baru (ms)
     * @param initialRemainingMs sisa waktu cooldown awal (ms)
     * @param canSpawnMore       apakah kapasitas unit player masih mencukupi
     */
    public void reset(int cooldownDurationMs, int initialRemainingMs, boolean canSpawnMore) {
        this.cooldownDurationMs = Math.max(0, cooldownDurationMs);
        this.cooldownRemainingMs = Math.max(0, Math.min(this.cooldownDurationMs, initialRemainingMs));
        this.readyFlashMs = 0;
        refreshEnabled(canSpawnMore);
    }

    /**
     * Memulai cooldown penuh setelah spawn unit berhasil dilakukan.
     */
    public void startCooldown() {
        this.cooldownRemainingMs = this.cooldownDurationMs;
        this.readyFlashMs = 0;
        this.enabled = (this.cooldownRemainingMs <= 0) && this.enabled;
    }

    /**
     * Memperbarui sisa cooldown berdasarkan delta waktu permainan dan kapasitas unit player.
     * Memicu kilau singkat ketika sisa cooldown tepat mencapai nol.
     *
     * @param deltaMs      selang waktu berlalu sejak update sebelumnya (ms)
     * @param canSpawnMore apakah kapasitas unit player masih tersedia
     */
    public void update(int deltaMs, boolean canSpawnMore) {
        if (deltaMs > 0) {
            boolean wasCooling = cooldownRemainingMs > 0;
            if (wasCooling) {
                cooldownRemainingMs = Math.max(0, cooldownRemainingMs - deltaMs);
                // Aktifkan kilau transisi tepat saat cooldown selesai
                if (cooldownRemainingMs == 0) {
                    readyFlashMs = READY_FLASH_DURATION_MS;
                }
            } else if (readyFlashMs > 0) {
                readyFlashMs = Math.max(0, readyFlashMs - deltaMs);
            }
        }
        refreshEnabled(canSpawnMore);
    }

    /**
     * Memperbarui flag kesiapan tombol dari sisa cooldown dan kapasitas maksimum unit.
     *
     * @param canSpawnMore apakah masih diizinkan menambah unit player
     */
    public void refreshEnabled(boolean canSpawnMore) {
        this.enabled = canSpawnMore && cooldownRemainingMs <= 0;
    }

    // Getter peran unit yang terhubung dengan tombol ini
    public UnitRole getRole() {
        return role;
    }

    // Getter durasi cooldown penuh (ms)
    public int getCooldownDurationMs() {
        return cooldownDurationMs;
    }

    // Getter sisa waktu cooldown saat ini (ms)
    public int getCooldownRemainingMs() {
        return cooldownRemainingMs;
    }

    // Getter sisa durasi efek kilau siap pakai (ms)
    public int getReadyFlashMs() {
        return readyFlashMs;
    }

    // Mengecek apakah tombol masih berada dalam masa tunggu cooldown
    public boolean isCoolingDown() {
        return cooldownRemainingMs > 0;
    }

    // Mengecek apakah tombol aktif dan siap ditekan pemain
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Rasio sisa cooldown (0.0 berarti siap, 1.0 berarti cooldown baru dimulai).
     *
     * @return progres cooldown pada rentang 0.0f hingga 1.0f
     */
    public float getCooldownProgress() {
        if (cooldownDurationMs <= 0 || cooldownRemainingMs <= 0) {
            return 0f;
        }
        return Math.min(1f, (float) cooldownRemainingMs / cooldownDurationMs);
    }

    /**
     * Sisa waktu cooldown dalam detik penuh dibulatkan ke atas.
     *
     * @return jumlah detik tersisa (0 jika sudah siap)
     */
    public int getRemainingSecondsCeil() {
        if (cooldownRemainingMs <= 0) {
            return 0;
        }
        return (int) Math.ceil(cooldownRemainingMs / 1000.0);
    }
}

