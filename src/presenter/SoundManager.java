/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : SoundManager.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Pengelola pemutaran Background Music (BGM) dan Sound Effect (SFX)
             secara non-blocking menggunakan Java Sound API.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.GameSettings;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pengelola pemutaran Background Music (BGM) dan Sound Effect (SFX) secara non-blocking.
 * Menggunakan Java Sound API ({@link javax.sound.sampled.Clip}) dengan caching audio di memori
 * dan penanganan error yang aman agar kegagalan audio tidak menghentikan permainan.
 */
public class SoundManager {
    /** Pengurangan volume dasar BGM dalam desibel agar tidak menutupi sound effect. */
    private static final float BGM_BASE_OFFSET_DB = -6.0f;
    /** Pengurangan volume dasar SFX dalam desibel. */
    private static final float SFX_BASE_OFFSET_DB = 0.0f;
    /** Batas maksimum SFX yang diputar bersamaan agar tidak menumpuk berlebihan. */
    private static final int MAX_CONCURRENT_SFX = 12;

    private static final class CachedAudio {
        final AudioFormat format;
        final byte[] data;

        CachedAudio(AudioFormat format, byte[] data) {
            this.format = format;
            this.data = data;
        }
    }

    private final Map<SoundType, CachedAudio> audioCache = new ConcurrentHashMap<>();
    private final AtomicInteger activeSfxCount = new AtomicInteger(0);
    private final ExecutorService audioExecutor;
    private final Object bgmLock = new Object();
    private Clip bgmClip;
    private volatile boolean bgmShouldPlay = false;
    private volatile int masterVolume = 80;
    private volatile int bgmVolume = 70;
    private volatile int sfxVolume = 90;
    private volatile boolean bgmEnabled = true;
    private volatile boolean sfxEnabled = true;

    /**
     * Membuat SoundManager dengan thread pool daemon untuk pemuatan dan pemutaran audio non-blocking.
     */
    public SoundManager() {
        this.audioExecutor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "game-audio");
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * Menerapkan pengaturan volume dan status mute dari {@link GameSettings} secara langsung.
     *
     * @param settings objek pengaturan game aktif
     */
    public void applySettings(GameSettings settings) {
        if (settings == null) return;
        this.masterVolume = settings.getMasterVolume();
        this.bgmVolume = settings.getBgmVolume();
        this.sfxVolume = settings.getSfxVolume();
        this.bgmEnabled = settings.isBgmEnabled();
        this.sfxEnabled = settings.isSfxEnabled();

        if (audioExecutor.isShutdown()) return;
        audioExecutor.execute(() -> {
            synchronized (bgmLock) {
                if (bgmClip != null && bgmClip.isOpen()) {
                    applyGain(bgmClip, computeGainDb(masterVolume, bgmVolume, BGM_BASE_OFFSET_DB));
                    if (!bgmEnabled || masterVolume == 0 || bgmVolume == 0) {
                        if (bgmClip.isRunning()) {
                            bgmClip.stop();
                        }
                    } else if (bgmShouldPlay && !bgmClip.isRunning()) {
                        bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                    }
                } else if (bgmEnabled && bgmShouldPlay && ensureBgmClipLoaded()) {
                    bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                }
            }
        });
    }

    /**
     * Memutar sound effect secara asynchronous tanpa memblokir game loop atau UI thread.
     *
     * @param type jenis sound effect yang akan diputar
     */
    public void playSfx(SoundType type) {
        if (type == null || type.isBgm() || audioExecutor.isShutdown()) {
            return;
        }
        if (!sfxEnabled || masterVolume == 0 || sfxVolume == 0) {
            return;
        }
        if (activeSfxCount.get() >= MAX_CONCURRENT_SFX) {
            return;
        }
        audioExecutor.execute(() -> playSfxInternal(type));
    }

    /**
     * Memulai atau melanjutkan pemutaran BGM utama secara loop terus-menerus.
     */
    public void startBgm() {
        bgmShouldPlay = true;
        if (audioExecutor.isShutdown()) {
            return;
        }
        audioExecutor.execute(() -> {
            synchronized (bgmLock) {
                if (!bgmShouldPlay || !bgmEnabled || masterVolume == 0 || bgmVolume == 0) {
                    return;
                }
                if (!ensureBgmClipLoaded()) {
                    return;
                }
                if (!bgmClip.isRunning()) {
                    bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
                }
            }
        });
    }

    /**
     * Mengulang BGM dari awal (frame ke-0) secara loop.
     */
    public void restartBgm() {
        bgmShouldPlay = true;
        if (audioExecutor.isShutdown()) {
            return;
        }
        audioExecutor.execute(() -> {
            synchronized (bgmLock) {
                if (!bgmShouldPlay || !bgmEnabled || masterVolume == 0 || bgmVolume == 0) {
                    return;
                }
                if (!ensureBgmClipLoaded()) {
                    return;
                }
                bgmClip.stop();
                bgmClip.setFramePosition(0);
                bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        });
    }

    /**
     * Menjeda BGM sementara tanpa mereset posisi pemutaran.
     */
    public void pauseBgm() {
        bgmShouldPlay = false;
        if (audioExecutor.isShutdown()) {
            return;
        }
        audioExecutor.execute(() -> {
            synchronized (bgmLock) {
                if (bgmClip != null && bgmClip.isRunning()) {
                    bgmClip.stop();
                }
            }
        });
    }

    /**
     * Melanjutkan BGM dari posisi terakhir setelah dijeda.
     */
    public void resumeBgm() {
        startBgm();
    }

    /**
     * Menghentikan BGM dan mereset posisinya ke awal.
     */
    public void stopBgm() {
        bgmShouldPlay = false;
        if (audioExecutor.isShutdown()) {
            return;
        }
        audioExecutor.execute(() -> {
            synchronized (bgmLock) {
                if (bgmClip != null) {
                    bgmClip.stop();
                    bgmClip.setFramePosition(0);
                }
            }
        });
    }

    /**
     * Melepaskan seluruh resource audio yang sedang digunakan.
     */
    public void dispose() {
        bgmShouldPlay = false;
        synchronized (bgmLock) {
            if (bgmClip != null) {
                try {
                    bgmClip.stop();
                    bgmClip.close();
                } catch (Exception ignored) {
                }
                bgmClip = null;
            }
        }
        audioCache.clear();
        audioExecutor.shutdownNow();
    }

    private void playSfxInternal(SoundType type) {
        if (activeSfxCount.get() >= MAX_CONCURRENT_SFX) {
            return;
        }
        CachedAudio cached = getOrLoadAudio(type);
        if (cached == null) {
            return;
        }

        Clip clip = null;
        try {
            clip = AudioSystem.getClip();
            final Clip activeClip = clip;
            activeSfxCount.incrementAndGet();
            activeClip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    activeClip.close();
                    activeSfxCount.decrementAndGet();
                }
            });
            activeClip.open(cached.format, cached.data, 0, cached.data.length);
            applyGain(activeClip, computeGainDb(masterVolume, sfxVolume, SFX_BASE_OFFSET_DB));
            activeClip.start();
        } catch (Exception e) {
            if (clip != null) {
                try {
                    clip.close();
                } catch (Exception ignored) {
                }
                activeSfxCount.updateAndGet(c -> Math.max(0, c - 1));
            }
            System.err.println("WARNING: Gagal memutar SFX " + type.getPath() + ": " + e.getMessage());
        }
    }

    private boolean ensureBgmClipLoaded() {
        if (bgmClip != null && bgmClip.isOpen()) {
            return true;
        }
        CachedAudio cached = getOrLoadAudio(SoundType.BGM_GAMELOOP);
        if (cached == null) {
            return false;
        }
        try {
            bgmClip = AudioSystem.getClip();
            bgmClip.open(cached.format, cached.data, 0, cached.data.length);
            applyGain(bgmClip, computeGainDb(masterVolume, bgmVolume, BGM_BASE_OFFSET_DB));
            return true;
        } catch (Exception e) {
            if (bgmClip != null) {
                try {
                    bgmClip.close();
                } catch (Exception ignored) {
                }
                bgmClip = null;
            }
            System.err.println("WARNING: Gagal memuat BGM " + SoundType.BGM_GAMELOOP.getPath() + ": " + e.getMessage());
            return false;
        }
    }

    private CachedAudio getOrLoadAudio(SoundType type) {
        CachedAudio cached = audioCache.get(type);
        if (cached != null) {
            return cached;
        }
        File file = new File(type.getPath());
        if (!file.exists() || !file.isFile()) {
            System.err.println("WARNING: File audio tidak ditemukan: " + type.getPath());
            return null;
        }
        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(file)) {
            AudioFormat baseFormat = rawStream.getFormat();
            AudioFormat pcmFormat = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                baseFormat.getSampleRate(),
                16,
                baseFormat.getChannels(),
                baseFormat.getChannels() * 2,
                baseFormat.getSampleRate(),
                false
            );
            try (AudioInputStream decodedStream = AudioSystem.getAudioInputStream(pcmFormat, rawStream)) {
                byte[] bytes = readAllBytes(decodedStream);
                CachedAudio loaded = new CachedAudio(pcmFormat, bytes);
                audioCache.putIfAbsent(type, loaded);
                return audioCache.get(type);
            }
        } catch (Exception e) {
            System.err.println("WARNING: Gagal membaca file audio " + type.getPath() + ": " + e.getMessage());
            return null;
        }
    }

    private byte[] readAllBytes(AudioInputStream stream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int read;
        while ((read = stream.read(chunk)) != -1) {
            buffer.write(chunk, 0, read);
        }
        return buffer.toByteArray();
    }

    private float computeGainDb(int masterPct, int channelPct, float baseOffsetDb) {
        double linear = (Math.max(0, Math.min(100, masterPct)) / 100.0)
                      * (Math.max(0, Math.min(100, channelPct)) / 100.0);
        if (linear <= 0.0001) {
            return -80.0f;
        }
        return (float) (20.0 * Math.log10(linear)) + baseOffsetDb;
    }

    private void applyGain(Clip clip, float gainDb) {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        try {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float clamped = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), gainDb));
            gain.setValue(clamped);
        } catch (IllegalArgumentException ignored) {
        }
    }
}
