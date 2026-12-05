/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : WaterFoam.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model state satu efek busa air (posisi, ukuran, dan frame
             animasi aktif). Tidak mengandung detail rendering.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

/**
 * Class model state satu efek animasi busa air di tepian perairan peta.
 * Menyimpan posisi, dimensi sprite, dan indeks frame animasi aktif.
 */
public class WaterFoam {
    /** Jumlah total frame dalam satu siklus animasi busa air. */
    public static final int TOTAL_FRAMES = 16;

    // Posisi gambar di layar (dalam pixel)
    private int x, y;

    // Ukuran tampilan sprite di layar (96x96 pixel mencakup tile tengah 32x32 beserta cipratan)
    private int width = 96;
    private int height = 96;

    // Frame animasi aktif
    private int frameIdx;

    /**
     * Constructor : membuat state busa air pada koordinat layar tertentu.
     *
     * @param x               posisi X di layar
     * @param y               posisi Y di layar
     * @param initialFrameIdx frame awal animasi agar tidak serempak kaku
     */
    public WaterFoam(int x, int y, int initialFrameIdx) {
        this.x = x;
        this.y = y;
        this.frameIdx = Math.abs(initialFrameIdx) % TOTAL_FRAMES;
    }

    /**
     * Menggeser frame animasi ke frame berikutnya (looping 0..15).
     */
    public void update() {
        frameIdx = (frameIdx + 1) % TOTAL_FRAMES;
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

    // Getter indeks frame animasi aktif
    public int getFrameIdx() {
        return frameIdx;
    }

    // Jumlah frame pada satu siklus animasi busa air
    public int getTotalFrames() {
        return TOTAL_FRAMES;
    }

    // Setter indeks frame animasi aktif (di-modulo totalFrames agar selalu dalam rentang valid)
    public void setFrameIdx(int frameIdx) {
        this.frameIdx = Math.abs(frameIdx) % TOTAL_FRAMES;
    }
}
