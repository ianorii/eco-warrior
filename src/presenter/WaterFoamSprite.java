/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : WaterFoamSprite.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class sprite untuk menampilkan dan menganimasikan efek
             busa air (water foam) di pinggiran daratan yang bersentuhan
             dengan air
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class WaterFoamSprite {
    // Posisi gambar di layar (dalam pixel)
    private int x, y;

    // Ukuran tampilan sprite di layar (96x96 pixel mencakup tile tengah 32x32 beserta cipratan)
    private int width = 96;
    private int height = 96;

    // Sprite sheet water foam dan konfigurasi frame
    private BufferedImage spriteSheet;
    private int frameIndex;
    private final int totalFrames = 16;
    private final int frameWidth = 96;
    private final int frameHeight = 96;

    /**
     * Constructor : membuat sprite busa air pada koordinat layar tertentu.
     *
     * @param spriteSheet  gambar sprite sheet Water Foam.png (1536x96)
     * @param x            posisi X di layar
     * @param y            posisi Y di layar
     * @param initialFrame frame awal animasi agar tidak serempak kaku
     */
    public WaterFoamSprite(BufferedImage spriteSheet, int x, int y, int initialFrame) {
        this.spriteSheet = spriteSheet;
        this.x = x;
        this.y = y;
        this.frameIndex = Math.abs(initialFrame) % totalFrames;
    }

    /**
     * Menggeser frame animasi ke frame berikutnya (looping 0..15).
     */
    public void update() {
        frameIndex = (frameIndex + 1) % totalFrames;
    }

    /**
     * Menggambar frame aktif sprite busa air ke canvas panel.
     *
     * @param g2d objek Graphics2D untuk menggambar
     */
    public void draw(Graphics2D g2d) {
        if (spriteSheet == null) return;

        int srcX = frameIndex * frameWidth;
        int srcY = 0;

        g2d.drawImage(
            spriteSheet,
            x, y, x + width, y + height,
            srcX, srcY, srcX + frameWidth, srcY + frameHeight,
            null
        );
    }

    // Getter posisi koordinat X sprite di layar
    public int getX() {
        return x;
    }

    // Setter posisi koordinat X sprite di layar
    public void setX(int x) {
        this.x = x;
    }

    // Getter posisi koordinat Y sprite di layar
    public int getY() {
        return y;
    }

    // Setter posisi koordinat Y sprite di layar
    public void setY(int y) {
        this.y = y;
    }

    // Getter lebar sprite
    public int getWidth() {
        return width;
    }

    // Setter lebar sprite
    public void setWidth(int width) {
        this.width = width;
    }

    // Getter tinggi sprite
    public int getHeight() {
        return height;
    }

    // Setter tinggi sprite
    public void setHeight(int height) {
        this.height = height;
    }

    // Getter indeks frame animasi aktif saat ini
    public int getFrameIndex() {
        return frameIndex;
    }

    // Setter indeks frame animasi aktif (di-modulo totalFrames agar selalu dalam rentang valid)
    public void setFrameIndex(int frameIndex) {
        this.frameIndex = Math.abs(frameIndex) % totalFrames;
    }
}

