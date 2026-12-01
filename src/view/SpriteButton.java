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

public class SpriteButton extends JButton {
    private static final Color TEXT_SHADOW = new Color(20, 26, 34);

    private final BufferedImage regularSheet;
    private final BufferedImage pressedSheet;
    private final boolean roundButton;

    private BufferedImage iconImg;
    private boolean pauseSymbol = false;

    private BufferedImage bakedRegular;
    private BufferedImage bakedPressed;
    private int bakedW = -1;
    private int bakedH = -1;

    /**
     * Constructor : membuat tombol bergambar dengan teks, ikon opsional, dan ukuran tetap.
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

    // Mengganti ikon gambar tombol secara dinamis
    public void setIconImg(BufferedImage iconImg) {
        if (this.iconImg != iconImg) {
            this.iconImg = iconImg;
            repaint();
        }
    }

    // Mengaktifkan simbol jeda (||) pada tombol tanpa ikon eksternal
    public void setPauseSymbol(boolean pauseSymbol) {
        if (this.pauseSymbol != pauseSymbol) {
            this.pauseSymbol = pauseSymbol;
            repaint();
        }
    }

    private void ensureBakedImages(int w, int h) {
        if (w <= 0 || h <= 0 || (bakedW == w && bakedH == h)) return;
        bakedW = w;
        bakedH = h;
        if (roundButton) {
            bakedRegular = bakeRoundButton(regularSheet, w, h, false);
            bakedPressed = bakeRoundButton(pressedSheet, w, h, true);
        } else {
            bakedRegular = UiSpriteRenderer.buildNineSlice5x5Image(
                regularSheet, w, h, 0.5f, 19, 17, 19, 17
            );
            bakedPressed = UiSpriteRenderer.buildNineSlice5x5Image(
                pressedSheet, w, h, 0.5f, 14, 28, 14, 15
            );
        }
    }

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
