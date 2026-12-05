/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SpawnAvatarButton.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Komponen tombol spawn unit berbentuk kotak pixel dengan avatar karakter,
             indikator overlay cooldown menyusut atas-ke-bawah, angka detik FontSet,
             avatar grayscale ter-cache saat kapasitas penuh, badge hotkey, dan efek getar.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.SpawnButtonState;

import javax.swing.JButton;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ColorConvertOp;

/**
 * Komponen tombol spawn unit berbentuk kotak pixel dengan avatar karakter.
 * Menampilkan indikator overlay cooldown menyusut atas-ke-bawah, angka hitung
 * mundur FontSet, avatar grayscale saat batas kapasitas unit penuh, badge hotkey,
 * serta animasi getar (shake) saat klik ditolak.
 */
public class SpawnAvatarButton extends JButton {
    // Palet warna overlay cooldown, indikator kapasitas penuh, dan bayangan countdown
    private static final Color COOLDOWN_DIM = new Color(8, 12, 18, 130);
    private static final Color COOLDOWN_WIPE = new Color(10, 14, 22, 165);
    private static final Color COOLDOWN_EDGE = new Color(155, 225, 255, 210);
    private static final Color CAP_TINT = new Color(165, 34, 34, 58);
    private static final Color CAP_BORDER = new Color(228, 66, 60, 230);
    private static final Color COUNTDOWN_SHADOW = new Color(12, 16, 22, 215);

    // Konstanta ukuran badge dan durasi animasi umpan balik tombol
    private static final int BADGE_SIZE = 22;
    private static final int SHAKE_DURATION_MS = 150;
    private static final int HOTKEY_PRESS_DURATION_MS = 110;

    private final String hotkeyLabel;           // Teks angka hotkey pada sudut tombol (mis. "1" atau "2")
    private final BufferedImage regularSheet;   // Sprite sheet kotak tombol normal
    private final BufferedImage pressedSheet;   // Sprite sheet kotak tombol tertekan
    private final BufferedImage numberFontSheet;// Sprite sheet angka FontSet untuk countdown dan badge

    // Gambar komponen dan avatar yang sudah dipanggang/di-cache
    private final BufferedImage bakedRegular;
    private final BufferedImage bakedPressed;
    private final BufferedImage bakedHotkeyBadge;
    private final BufferedImage cachedColorAvatar;
    private final BufferedImage cachedGrayAvatar;

    private SpawnButtonState buttonState;       // Snapshot status spawn & cooldown terkini dari presenter
    private boolean atUnitCap = false;          // Penanda kapasitas unit player sudah mencapai batas

    private long shakeUntilMs = 0L;             // Batas waktu animasi getar penolakan (epoch ms)
    private long hotkeyPressedUntilMs = 0L;     // Batas waktu animasi tekan dari hotkey (epoch ms)

    /**
     * Constructor : menyiapkan sprite tombol, cache avatar warna/grayscale, dan badge hotkey.
     *
     * @param hotkeyLabel     label angka hotkey pada sudut kiri atas tombol
     * @param avatarSheet     gambar avatar unit untuk ditampilkan di tengah tombol
     * @param regularSheet    sprite sheet tombol kotak dalam keadaan normal
     * @param pressedSheet    sprite sheet tombol kotak dalam keadaan ditekan
     * @param numberFontSheet sprite sheet angka FontSet untuk countdown & label hotkey
     * @param size            ukuran sisi tombol persegi dalam piksel
     */
    public SpawnAvatarButton(String hotkeyLabel,
                             BufferedImage avatarSheet,
                             BufferedImage regularSheet,
                             BufferedImage pressedSheet,
                             BufferedImage numberFontSheet,
                             int size) {
        super("");
        this.hotkeyLabel = (hotkeyLabel != null) ? hotkeyLabel : "";
        this.regularSheet = regularSheet;
        this.pressedSheet = pressedSheet;
        this.numberFontSheet = numberFontSheet;

        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);

        this.bakedRegular = bakeSquareButton(this.regularSheet, size, false);
        this.bakedPressed = bakeSquareButton(this.pressedSheet, size, true);
        this.bakedHotkeyBadge = bakeSquareButton(this.regularSheet, BADGE_SIZE, false);

        int avatarBox = Math.max(24, size - 16);
        this.cachedColorAvatar = buildScaledAvatar(avatarSheet, avatarBox);
        this.cachedGrayAvatar = buildGrayscaleAvatar(this.cachedColorAvatar);
    }

    /**
     * Memperbarui snapshot state tombol dari presenter sebelum digambar ulang.
     *
     * @param state     status tombol spawn (enabled, cooldown, ready flash)
     * @param atUnitCap true jika jumlah unit player sudah mencapai batas maksimum
     */
    public void syncState(SpawnButtonState state, boolean atUnitCap) {
        this.buttonState = state;
        this.atUnitCap = atUnitCap;
    }

    /**
     * Memicu animasi tombol tertekan singkat agar feedback hotkey identik dengan klik mouse.
     */
    public void triggerHotkeyPress() {
        this.hotkeyPressedUntilMs = System.currentTimeMillis() + HOTKEY_PRESS_DURATION_MS;
        repaint();
    }

    /**
     * Memicu getaran kecil (~2 px, 150 ms) saat tombol diklik dalam kondisi nonaktif.
     */
    public void triggerRejectShake() {
        this.shakeUntilMs = System.currentTimeMillis() + SHAKE_DURATION_MS;
        repaint();
    }

    /**
     * Memeriksa apakah tombol sedang menjalankan animasi sementara sehingga perlu repaint berkala.
     *
     * @return true selama animasi getar, tekan hotkey, atau kilau siap masih aktif
     */
    public boolean needsAnimationRepaint() {
        long now = System.currentTimeMillis();
        if (now < shakeUntilMs || now < hotkeyPressedUntilMs) {
            return true;
        }
        return buttonState != null && buttonState.getReadyFlashMs() > 0;
    }

    /**
     * Memanggang sprite tombol persegi dari koordinat piksel efektifnya ke ukuran tetap.
     *
     * @param sheet   sprite sheet tombol kotak
     * @param size    ukuran sisi gambar hasil dalam piksel
     * @param pressed true jika memakai koordinat state tertekan
     * @return gambar tombol persegi yang siap digambar, atau null jika tidak valid
     */
    private BufferedImage bakeSquareButton(BufferedImage sheet, int size, boolean pressed) {
        if (sheet == null || size <= 0) return null;
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        // Bounds piksel SmallBlueSquareButton: Regular (19,17)-(109,111), Pressed (14,28)-(114,113)
        int sx1 = pressed ? 14 : 19;
        int sy1 = pressed ? 28 : 17;
        int sx2 = pressed ? 114 : 109;
        int sy2 = pressed ? 113 : 111;
        g.drawImage(sheet, 0, 0, size, size, sx1, sy1, sx2, sy2, null);
        g.dispose();
        return out;
    }

    /**
     * Memangkas ruang transparan di sekeliling avatar lalu menskalakannya secara proporsional ke dalam kotak.
     *
     * @param sheet   gambar sumber avatar
     * @param boxSize ukuran kotak target dalam piksel
     * @return gambar avatar terpusat berukuran boxSize x boxSize, atau null jika kosong
     */
    private BufferedImage buildScaledAvatar(BufferedImage sheet, int boxSize) {
        if (sheet == null || boxSize <= 0) return null;
        Rectangle bounds = findOpaqueBounds(sheet);
        if (bounds.width <= 0 || bounds.height <= 0) return null;

        float scale = Math.min((float) boxSize / bounds.width, (float) boxSize / bounds.height);
        int dw = Math.max(1, Math.round(bounds.width * scale));
        int dh = Math.max(1, Math.round(bounds.height * scale));
        int dx = (boxSize - dw) / 2;
        int dy = (boxSize - dh) / 2;

        BufferedImage out = new BufferedImage(boxSize, boxSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(
            sheet,
            dx, dy, dx + dw, dy + dh,
            bounds.x, bounds.y, bounds.x + bounds.width, bounds.y + bounds.height,
            null
        );
        g.dispose();
        return out;
    }

    /**
     * Mengonversi gambar avatar berwarna menjadi versi grayscale untuk status kapasitas unit penuh.
     *
     * @param colorImg gambar avatar berwarna yang sudah diskalakan
     * @return gambar avatar grayscale, atau null jika input null
     */
    private BufferedImage buildGrayscaleAvatar(BufferedImage colorImg) {
        if (colorImg == null) return null;
        BufferedImage gray = new BufferedImage(colorImg.getWidth(), colorImg.getHeight(), BufferedImage.TYPE_INT_ARGB);
        ColorConvertOp op = new ColorConvertOp(ColorSpace.getInstance(ColorSpace.CS_GRAY), null);
        op.filter(colorImg, gray);
        return gray;
    }

    /**
     * Mencari batas persegi minimum yang melingkupi seluruh piksel tidak transparan (alpha &gt; 10).
     *
     * @param img gambar yang akan dipindai batas opaknya
     * @return persegi bounding box piksel aktif
     */
    private Rectangle findOpaqueBounds(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) > 10) {
                    if (x < minX) minX = x;
                    if (y < minY) minY = y;
                    if (x > maxX) maxX = x;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            return new Rectangle(0, 0, w, h);
        }
        return new Rectangle(minX, minY, (maxX - minX) + 1, (maxY - minY) + 1);
    }

    /**
     * Menggambar latar tombol, avatar unit, efek hover/kilau siap, overlay cooldown,
     * indikator batas kapasitas unit, serta badge hotkey.
     *
     * @param g objek grafis Swing
     */
    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Hitung offset getaran horizontal bila tombol baru saja menolak input
        long now = System.currentTimeMillis();
        int shakeOffsetX = 0;
        if (now < shakeUntilMs) {
            double phase = ((shakeUntilMs - now) / (double) SHAKE_DURATION_MS) * Math.PI * 5.0;
            shakeOffsetX = (int) Math.round(Math.sin(phase) * 2.2);
        }

        boolean coolingDown = buttonState != null && buttonState.isCoolingDown();
        boolean ready = buttonState != null && buttonState.isEnabled() && !atUnitCap && !coolingDown;
        boolean pressedVisual = getModel().isPressed() || now < hotkeyPressedUntilMs;
        int pressOffsetY = pressedVisual ? 2 : 0;

        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        BufferedImage baseImg = (pressedVisual && bakedPressed != null) ? bakedPressed : bakedRegular;
        if (baseImg != null) {
            g2d.drawImage(baseImg, shakeOffsetX, 0, w, h, null);
        }

        int faceX = shakeOffsetX + 7;
        int faceY = 5 + pressOffsetY;
        int faceW = Math.max(8, w - 14);
        int faceH = Math.max(8, h - 15);

        // Gunakan avatar grayscale saat kapasitas penuh dan tombol tidak sedang cooldown
        BufferedImage avatar = (atUnitCap && !coolingDown && cachedGrayAvatar != null)
            ? cachedGrayAvatar
            : cachedColorAvatar;
        if (avatar != null) {
            int ax = faceX + (faceW - avatar.getWidth()) / 2;
            int ay = faceY + (faceH - avatar.getHeight()) / 2;
            g2d.drawImage(avatar, ax, ay, null);
        }

        if (ready && getModel().isRollover() && !pressedVisual) {
            g2d.setColor(new Color(255, 255, 255, 34));
            g2d.fillRoundRect(faceX, faceY, faceW, faceH, 8, 8);
        }
        if (ready && buttonState.getReadyFlashMs() > 0) {
            int alpha = Math.min(145, Math.max(20, (buttonState.getReadyFlashMs() * 145) / 220));
            g2d.setColor(new Color(255, 250, 220, alpha));
            g2d.fillRoundRect(faceX, faceY, faceW, faceH, 8, 8);
        }

        // Overlay cooldown: latar gelap + tirai progres menyusut dari atas ke bawah + angka detik
        if (coolingDown) {
            g2d.setColor(COOLDOWN_DIM);
            g2d.fillRoundRect(faceX, faceY, faceW, faceH, 8, 8);

            float progress = buttonState.getCooldownProgress();
            int overlayH = Math.round(faceH * progress);
            if (overlayH > 0) {
                int overlayY = faceY + (faceH - overlayH);
                Composite oldClip = g2d.getComposite();
                java.awt.Shape prevClip = g2d.getClip();
                g2d.clipRect(faceX, overlayY, faceW, overlayH);
                g2d.setColor(COOLDOWN_WIPE);
                g2d.fillRoundRect(faceX, faceY, faceW, faceH, 8, 8);
                g2d.setClip(prevClip);
                g2d.setComposite(oldClip);

                // Garis tepi terang sebagai penanda batas tirai cooldown yang bergerak turun
                g2d.setColor(COOLDOWN_EDGE);
                g2d.fillRect(faceX + 2, overlayY, Math.max(1, faceW - 4), 2);
            }

            String secText = String.valueOf(buttonState.getRemainingSecondsCeil());
            drawCenterCountdown(g2d, secText, faceX, faceY, faceW, faceH);
        }

        // Bingkai merah bila jumlah unit pemain sudah mencapai batas maksimum
        if (atUnitCap) {
            if (!coolingDown) {
                g2d.setColor(CAP_TINT);
                g2d.fillRoundRect(faceX, faceY, faceW, faceH, 8, 8);
            }
            g2d.setColor(CAP_BORDER);
            g2d.setStroke(new BasicStroke(2.2f));
            g2d.drawRoundRect(faceX, faceY, faceW - 1, faceH - 1, 8, 8);
        }

        // Badge angka hotkey di pojok kiri atas tombol
        if (!hotkeyLabel.isEmpty()) {
            int bx = shakeOffsetX + 2;
            int by = 2 + pressOffsetY;
            if (bakedHotkeyBadge != null) {
                g2d.drawImage(bakedHotkeyBadge, bx, by, BADGE_SIZE, BADGE_SIZE, null);
            }
            if (numberFontSheet != null) {
                int numH = 11;
                int numW = UiSpriteRenderer.measureBitmapNumberWidth(hotkeyLabel, numH, 1);
                int nx = bx + (BADGE_SIZE - numW) / 2;
                int ny = by + (BADGE_SIZE - numH) / 2 - 1;
                UiSpriteRenderer.drawBitmapNumber(g2d, numberFontSheet, hotkeyLabel, nx, ny, numH, 1);
            }
        }

        // Border panel sudut (Cursor_04) saat kursor diarahkan ke kartu spawn
        if (getModel().isRollover() && !pressedVisual) {
            UiSpriteRenderer.drawCornerBorder(
                g2d,
                UiSpriteRenderer.getCursorBorderImage(),
                shakeOffsetX, 0, w, h,
                0.78f,
                ready ? 1.0f : 0.70f
            );
        }

        g2d.dispose();
    }

    /**
     * Menggambar angka sisa waktu cooldown di tengah wajah tombol dengan latar kotak gelap.
     *
     * @param g2d     objek grafis tujuan
     * @param secText teks angka detik tersisa
     * @param faceX   posisi X area wajah tombol
     * @param faceY   posisi Y area wajah tombol
     * @param faceW   lebar area wajah tombol
     * @param faceH   tinggi area wajah tombol
     */
    private void drawCenterCountdown(Graphics2D g2d, String secText, int faceX, int faceY, int faceW, int faceH) {
        int digitH = 24;
        if (numberFontSheet != null) {
            int textW = UiSpriteRenderer.measureBitmapNumberWidth(secText, digitH, 1);
            int padW = Math.max(28, textW + 14);
            int padH = digitH + 8;
            int px = faceX + (faceW - padW) / 2;
            int py = faceY + (faceH - padH) / 2;

            g2d.setColor(COUNTDOWN_SHADOW);
            g2d.fillRoundRect(px, py, padW, padH, 8, 8);

            int nx = faceX + (faceW - textW) / 2;
            int ny = faceY + (faceH - digitH) / 2;
            UiSpriteRenderer.drawBitmapNumber(g2d, numberFontSheet, secText, nx, ny, digitH, 1);
        }
    }
}

