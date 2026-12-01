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

public class SpawnButtonState {
    private static final int READY_FLASH_DURATION_MS = 220;

    private final UnitRole role;
    private int cooldownDurationMs;
    private int cooldownRemainingMs;
    private int readyFlashMs;
    private boolean enabled;

    public SpawnButtonState(UnitRole role, int cooldownDurationMs) {
        this.role = role;
        this.cooldownDurationMs = Math.max(0, cooldownDurationMs);
        this.cooldownRemainingMs = 0;
        this.readyFlashMs = 0;
        this.enabled = true;
    }

    /**
     * Mengatur ulang parameter cooldown tombol dan status awalnya.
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
     */
    public void update(int deltaMs, boolean canSpawnMore) {
        if (deltaMs > 0) {
            boolean wasCooling = cooldownRemainingMs > 0;
            if (wasCooling) {
                cooldownRemainingMs = Math.max(0, cooldownRemainingMs - deltaMs);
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
     */
    public void refreshEnabled(boolean canSpawnMore) {
        this.enabled = canSpawnMore && cooldownRemainingMs <= 0;
    }

    public UnitRole getRole() {
        return role;
    }

    public int getCooldownDurationMs() {
        return cooldownDurationMs;
    }

    public int getCooldownRemainingMs() {
        return cooldownRemainingMs;
    }

    public int getReadyFlashMs() {
        return readyFlashMs;
    }

    public boolean isCoolingDown() {
        return cooldownRemainingMs > 0;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Rasio sisa cooldown (0.0 berarti siap, 1.0 berarti cooldown baru dimulai).
     */
    public float getCooldownProgress() {
        if (cooldownDurationMs <= 0 || cooldownRemainingMs <= 0) {
            return 0f;
        }
        return Math.min(1f, (float) cooldownRemainingMs / cooldownDurationMs);
    }

    /**
     * Sisa waktu cooldown dalam detik penuh dibulatkan ke atas.
     */
    public int getRemainingSecondsCeil() {
        if (cooldownRemainingMs <= 0) {
            return 0;
        }
        return (int) Math.ceil(cooldownRemainingMs / 1000.0);
    }
}

