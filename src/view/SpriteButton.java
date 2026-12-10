/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SpriteButton.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Komponen tombol Swing bergambar aset sprite (9-slice persegi maupun
             tombol bulat) yang dipanggang ke gambar utuh agar bebas garis celah.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Komponen tombol Swing kustom bergambar sprite (tombol persegi panjang 9-slice
 * maupun tombol bulat). Latar tombol dipanggang (baked) menjadi satu gambar
 * agar bebas celah piksel saat dirender pada berbagai ukuran.
 */
public class SpriteButton extends JButton {
    private static final Color TEXT_SHADOW = new Color(20, 26, 34); // Warna bayangan teks/ikon tombol

    private BufferedImage regularSheet; // Sprite sheet kondisi tombol normal
    private BufferedImage pressedSheet; // Sprite sheet kondisi tombol ditekan
    private final boolean roundButton;        // Penanda varian tombol bulat (true) atau 9-slice (false)

    private BufferedImage iconImg;            // Gambar ikon opsional di sisi kiri atau tengah tombol
    private boolean pauseSymbol = false;      // Flag untuk menggambar simbol jeda (||) secara vektor

    private BufferedImage bakedRegular;       // Cache gambar tombol normal yang sudah dipanggang
    private BufferedImage bakedPressed;       // Cache gambar tombol ditekan yang sudah dipanggang
    private int bakedW = -1;                  // Lebar tombol terakhir saat gambar dipanggang
    private int bakedH = -1;                  // Tinggi tombol terakhir saat gambar dipanggang

    /**
     * Constructor : membuat tombol bergambar dengan teks, ikon opsional, dan ukuran tetap.
     *
     * @param text         teks label pada tombol
     * @param iconImg      gambar ikon opsional (boleh null)
     * @param regularSheet sprite sheet tombol dalam keadaan normal
     * @param pressedSheet sprite sheet tombol dalam keadaan ditekan
     * @param roundButton  true untuk tombol bulat, false untuk panel tombol 9-slice 5x5
     * @param width        lebar tetap tombol dalam piksel
     * @param height       tinggi tetap tombol dalam piksel
     */
    public SpriteButton(String text, BufferedImage iconImg,
                        BufferedImage regularSheet, BufferedImage pressedSheet,
                        boolean roundButton, int width, int height) {
        super(text);
        this.iconImg = iconImg;
        this.regularSheet = regularSheet;
        this.pressedSheet = pressedSheet;
        this.roundButton = roundButton;

        setPreferredSize(new Dimension(width, height));
        setMinimumSize(new Dimension(width, height));
        setMaximumSize(new Dimension(width, height));
        setFont(new Font("Monospaced", Font.BOLD, 19));
        setForeground(new Color(255, 248, 228));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
    }

    /**
     * Mengganti ikon gambar tombol secara dinamis lalu memicu gambar ulang.
     *
     * @param iconImg gambar ikon baru (atau null untuk menghilangkan ikon)
     */
    public void setIconImg(BufferedImage iconImg) {
        if (this.iconImg != iconImg) {
            this.iconImg = iconImg;
            repaint();
        }
    }

    /**
     * Mengganti sprite latar tombol secara dinamis (misal untuk status ON/OFF).
     */
    public void setBackgroundSprites(BufferedImage regularSheet, BufferedImage pressedSheet) {
        if (this.regularSheet != regularSheet || this.pressedSheet != pressedSheet) {
            this.regularSheet = regularSheet;
            this.pressedSheet = pressedSheet;
            this.bakedW = -1;
            this.bakedH = -1;
            repaint();
        }
    }

    /**
     * Mengaktifkan atau menonaktifkan simbol jeda (||) pada tombol tanpa ikon eksternal.
     *
     * @param pauseSymbol true untuk menampilkan simbol jeda, false untuk ikon/teks normal
     */
    public void setPauseSymbol(boolean pauseSymbol) {
        if (this.pauseSymbol != pauseSymbol) {
            this.pauseSymbol = pauseSymbol;
            repaint();
        }
    }

    /**
     * Memastikan gambar tombol kondisi normal dan tertekan sudah dipanggang (9-slice baking
     * atau pemotongan tombol bulat) sesuai dimensi komponen saat ini.
     *
     * @param w lebar tombol saat ini
     * @param h tinggi tombol saat ini
     */
    private void ensureBakedImages(int w, int h) {
        if (w <= 0 || h <= 0 || (bakedW == w && bakedH == h)) return;
        bakedW = w;
        bakedH = h;
        if (roundButton) {
            bakedRegular = bakeRoundButton(regularSheet, w, h, false);
            bakedPressed = bakeRoundButton(pressedSheet, w, h, true);
        } else {
            // Panggang tombol persegi panjang menggunakan 9-slice 5x5 dengan padding tepi aset
            bakedRegular = UiSpriteRenderer.buildNineSlice5x5Image(
                regularSheet, w, h, 0.5f, 19, 17, 19, 17
            );
            bakedPressed = UiSpriteRenderer.buildNineSlice5x5Image(
                pressedSheet, w, h, 0.5f, 14, 28, 14, 15
            );
        }
    }

    /**
     * Memanggang sprite tombol bulat dari area piksel efektifnya dengan interpolasi nearest-neighbor.
     *
     * @param sheet   sprite sheet tombol bulat
     * @param w       lebar tujuan
     * @param h       tinggi tujuan
     * @param pressed true jika menggunakan koordinat state tertekan
     * @return gambar tombol bulat yang siap digambar, atau null jika sheet kosong
     */
    private BufferedImage bakeRoundButton(BufferedImage sheet, int w, int h, boolean pressed) {
        if (sheet == null) return null;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int sx1 = pressed ? 12 : 20;
        int sy1 = pressed ? 28 : 17;
        int sx2 = pressed ? 116 : 108;
        int sy2 = pressed ? 113 : 111;
        g.drawImage(sheet, 0, 0, w, h, sx1, sy1, sx2, sy2, null);
        g.dispose();
        return out;
    }

    /**
     * Menggambar latar sprite tombol, efek sorot hover, serta isi tombol (simbol/ikon/teks).
     *
     * @param g objek grafis Swing
     */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        boolean pressed = getModel().isPressed();
        boolean hover = getModel().isRollover();

        ensureBakedImages(getWidth(), getHeight());
        BufferedImage btnImg = (pressed && bakedPressed != null) ? bakedPressed : bakedRegular;
        if (btnImg != null) {
            g2d.drawImage(btnImg, 0, 0, null);
        }

        // Sedikit efek sorot terang saat kursor berada di atas tombol
        if (hover && !pressed) {
            g2d.setColor(new Color(255, 255, 255, 28));
            g2d.fillRoundRect(6, 4, getWidth() - 12, getHeight() - 12, 12, 12);
        }

        drawButtonContent(g2d, pressed ? 3 : 0);

        g2d.dispose();
    }

    /**
     * Menggambar isi di bagian tengah tombol (simbol jeda atau kombinasi ikon dan teks).
     *
     * @param g2d     objek grafis tujuan
     * @param offsetY pergeseran vertikal isi saat tombol dalam keadaan tertekan
     */
    private void drawButtonContent(Graphics2D g2d, int offsetY) {
        int centerY = (getHeight() - (roundButton ? 4 : 6)) / 2 + offsetY;

        if (pauseSymbol) {
            int barW = Math.max(4, Math.round(getWidth() * 0.11f));
            int barH = Math.max(12, Math.round(getHeight() * 0.36f));
            int gap = Math.max(4, Math.round(getWidth() * 0.10f));
            int totalW = barW * 2 + gap;
            int bx = (getWidth() - totalW) / 2;
            int by = centerY - (barH / 2);

            g2d.setColor(TEXT_SHADOW);
            g2d.fillRoundRect(bx + 1, by + 2, barW, barH, 3, 3);
            g2d.fillRoundRect(bx + barW + gap + 1, by + 2, barW, barH, 3, 3);

            g2d.setColor(getForeground());
            g2d.fillRoundRect(bx, by, barW, barH, 3, 3);
            g2d.fillRoundRect(bx + barW + gap, by, barW, barH, 3, 3);
            return;
        }

        String label = getText();
        boolean hasText = label != null && !label.isEmpty();
        boolean hasIcon = iconImg != null;

        int iconSize = roundButton ? Math.max(18, Math.round(getWidth() * 0.44f)) : 20;
        int gap = (hasText && hasIcon) ? 7 : 0;

        g2d.setFont(getFont());
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        FontMetrics fm = g2d.getFontMetrics();
        int textW = hasText ? fm.stringWidth(label) : 0;
        int totalW = (hasIcon ? iconSize : 0) + gap + textW;

        int startX = (getWidth() - totalW) / 2;

        if (hasIcon) {
            Object oldHint = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int iconY = centerY - (iconSize / 2);
            g2d.drawImage(iconImg, startX, iconY, iconSize, iconSize, null);
            if (oldHint != null) {
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
            }
            startX += iconSize + gap;
        }

        if (hasText) {
            int textY = centerY + (fm.getAscent() - fm.getDescent()) / 2;
            g2d.setColor(TEXT_SHADOW);
            g2d.drawString(label, startX + 2, textY + 2);
            g2d.setColor(getForeground());
            g2d.drawString(label, startX, textY);
        }
    }
}
