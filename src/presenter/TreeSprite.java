/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : TreeSprite.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class sprite untuk menampilkan dan menganimasikan pohon
             (swaying tree) menggunakan sprite sheet dari assets
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class TreeSprite implements Comparable<TreeSprite> {
    // Posisi gambar di layar (dalam pixel)
    private int x, y;

    // Dimensi pohon di layar
    private int width = 96;   // 3 tile @ 32px = 96px
    private int height;       // 128px (Tree1 & Tree2) atau 96px (Tree3 & Tree4)

    // Tipe pohon (Tree1, Tree2, Tree3, Tree4)
    private String treeType;

    // Sprite sheet pohon dan konfigurasi frame
    private BufferedImage spriteSheet;
    private int frameIndex;
    private final int totalFrames = 8;
    private final int frameWidth = 96;

    /**
     * Constructor : membuat sprite pohon pada koordinat layar tertentu.
     *
     * @param treeType     nama tipe pohon (Tree1..Tree4)
     * @param spriteSheet  gambar sprite sheet pohon (768x128 atau 768x96)
     * @param x            posisi X di layar
     * @param y            posisi Y di layar
     * @param width        lebar sprite pohon (biasanya 96px)
     * @param height       tinggi sprite pohon (128px atau 96px)
     * @param initialFrame frame awal animasi agar tidak bergoyang serentak
     */
    public TreeSprite(String treeType, BufferedImage spriteSheet, int x, int y, int width, int height, int initialFrame) {
        this.treeType = treeType;
        this.spriteSheet = spriteSheet;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.frameIndex = Math.abs(initialFrame) % totalFrames;
    }

    /**
     * Menggeser frame animasi pohon ke frame berikutnya (looping 0..7).
     */
    public void update() {
        frameIndex = (frameIndex + 1) % totalFrames;
    }

    /**
     * Menggambar frame aktif sprite pohon ke canvas panel.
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
            srcX, srcY, srcX + frameWidth, srcY + height,
            null
        );
    }

    /**
     * Membandingkan koordinat Y pohon untuk keperluan depth sorting (z-ordering),
     * agar pohon di bagian bawah (depan) digambar di atas pohon di bagian atas (belakang).
     */
    @Override
    public int compareTo(TreeSprite other) {
        if (this.y != other.y) {
            return Integer.compare(this.y, other.y);
        }
        return Integer.compare(this.x, other.x);
    }

    // Getter posisi koordinat X pohon di layar
    public int getX() {
        return x;
    }

    // Setter posisi koordinat X pohon di layar
    public void setX(int x) {
        this.x = x;
    }

    // Getter posisi koordinat Y pohon di layar
    public int getY() {
        return y;
    }

    // Setter posisi koordinat Y pohon di layar
    public void setY(int y) {
        this.y = y;
    }

    // Getter lebar sprite pohon
    public int getWidth() {
        return width;
    }

    // Setter lebar sprite pohon
    public void setWidth(int width) {
        this.width = width;
    }

    // Getter tinggi sprite pohon
    public int getHeight() {
        return height;
    }

    // Setter tinggi sprite pohon
    public void setHeight(int height) {
        this.height = height;
    }

    // Getter jenis/tipe pohon (Tree1, Tree2, Tree3, Tree4)
    public String getTreeType() {
        return treeType;
    }

    // Setter jenis/tipe pohon
    public void setTreeType(String treeType) {
        this.treeType = treeType;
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

