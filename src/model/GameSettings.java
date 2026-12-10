package model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Model preferensi pengaturan permainan (volume audio, toggle BGM/SFX, dan tampilan FPS)
 * yang dimuat dan disimpan ke file {@code config/settings.properties} sebagai satu sumber kebenaran.
 */
public class GameSettings {
    private static final String SETTINGS_PATH = "config/settings.properties";

    private int masterVolume = 80;
    private int bgmVolume = 70;
    private int sfxVolume = 90;
    private boolean bgmEnabled = true;
    private boolean sfxEnabled = true;
    private boolean showFps = false;

    private final List<Runnable> listeners = new ArrayList<>();

    /**
     * Membuat instance GameSettings dan langsung memuat preferensi tersimpan jika ada.
     */
    public GameSettings() {
        load();
    }

    /**
     * Memuat preferensi dari {@code config/settings.properties}.
     * Jika file belum ada atau gagal dibaca, nilai default tetap digunakan.
     */
    public synchronized void load() {
        File file = new File(SETTINGS_PATH);
        if (!file.exists()) {
            return;
        }
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(file)) {
            props.load(fis);
            masterVolume = parseClampedInt(props.getProperty("audio.masterVolume"), 80);
            bgmVolume = parseClampedInt(props.getProperty("audio.bgmVolume"), 70);
            sfxVolume = parseClampedInt(props.getProperty("audio.sfxVolume"), 90);
            bgmEnabled = parseBoolean(props.getProperty("audio.bgmEnabled"), true);
            sfxEnabled = parseBoolean(props.getProperty("audio.sfxEnabled"), true);
            showFps = parseBoolean(props.getProperty("display.showFps"), false);
        } catch (IOException e) {
            System.err.println("WARNING: Gagal memuat settings.properties: " + e.getMessage());
        }
    }

    /**
     * Menyimpan preferensi saat ini ke {@code config/settings.properties}.
     */
    public synchronized void save() {
        File file = new File(SETTINGS_PATH);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        Properties props = new Properties();
        props.setProperty("audio.masterVolume", String.valueOf(masterVolume));
        props.setProperty("audio.bgmVolume", String.valueOf(bgmVolume));
        props.setProperty("audio.sfxVolume", String.valueOf(sfxVolume));
        props.setProperty("audio.bgmEnabled", String.valueOf(bgmEnabled));
        props.setProperty("audio.sfxEnabled", String.valueOf(sfxEnabled));
        props.setProperty("display.showFps", String.valueOf(showFps));
        try (FileOutputStream fos = new FileOutputStream(file)) {
            props.store(fos, "Eco Warrior Settings");
        } catch (IOException e) {
            System.err.println("WARNING: Gagal menyimpan settings.properties: " + e.getMessage());
        }
    }

    public synchronized void addChangeListener(Runnable listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    private void notifyListeners() {
        List<Runnable> snapshot;
        synchronized (this) {
            snapshot = new ArrayList<>(listeners);
        }
        for (Runnable listener : snapshot) {
            listener.run();
        }
    }

    public synchronized int getMasterVolume() { return masterVolume; }
    public synchronized int getBgmVolume() { return bgmVolume; }
    public synchronized int getSfxVolume() { return sfxVolume; }
    public synchronized boolean isBgmEnabled() { return bgmEnabled; }
    public synchronized boolean isSfxEnabled() { return sfxEnabled; }
    public synchronized boolean isShowFps() { return showFps; }

    public void setMasterVolume(int value) {
        synchronized (this) {
            this.masterVolume = clamp(value);
        }
        save();
        notifyListeners();
    }

    public void setBgmVolume(int value) {
        synchronized (this) {
            this.bgmVolume = clamp(value);
        }
        save();
        notifyListeners();
    }

    public void setSfxVolume(int value) {
        synchronized (this) {
            this.sfxVolume = clamp(value);
        }
        save();
        notifyListeners();
    }

    public void setBgmEnabled(boolean enabled) {
        synchronized (this) {
            this.bgmEnabled = enabled;
        }
        save();
        notifyListeners();
    }

    public void setSfxEnabled(boolean enabled) {
        synchronized (this) {
            this.sfxEnabled = enabled;
        }
        save();
        notifyListeners();
    }

    public void setShowFps(boolean showFps) {
        synchronized (this) {
            this.showFps = showFps;
        }
        save();
        notifyListeners();
    }

    private static int clamp(int val) {
        return Math.max(0, Math.min(100, val));
    }

    private static int parseClampedInt(String raw, int fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            return clamp(Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean parseBoolean(String raw, boolean fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        return Boolean.parseBoolean(raw.trim());
    }
}
