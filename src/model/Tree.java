/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Tree.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model state satu pohon beranimasi (posisi, ukuran, tipe,
             dan frame animasi aktif). Tidak mengandung detail rendering.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

/**
 * Class model state satu pohon beranimasi pada peta permainan.
 * Menyimpan posisi, ukuran sprite, tipe pohon, dan indeks frame animasi saat ini.
 */
public class Tree implements Comparable<Tree> {
    /** Jumlah total frame dalam satu siklus animasi goyangan pohon. */
    public static final int TOTAL_FRAMES = 8;

    // Posisi gambar di layar (dalam pixel)
    private int x, y;

    // Dimensi pohon di layar
    private int width = 96;   // 3 tile @ 32px = 96px
    private int height;       // 128px (Tree1 & Tree2) atau 96px (Tree3 & Tree4)

    // Tipe pohon (Tree1, Tree2, Tree3, Tree4)
    private String treeType;

    // Frame animasi aktif
    private int frameIdx;

    /**
     * Constructor : membuat state pohon pada koordinat layar tertentu.
     *
     * @param treeType        nama tipe pohon (Tree1..Tree4)
     * @param x               posisi X di layar
     * @param y               posisi Y di layar
     * @param width           lebar sprite pohon (biasanya 96px)
     * @param height          tinggi sprite pohon (128px atau 96px)
     * @param initialFrameIdx frame awal animasi agar tidak bergoyang serentak
     */
    public Tree(String treeType, int x, int y, int width, int height, int initialFrameIdx) {
        this.treeType = treeType;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.frameIdx = Math.abs(initialFrameIdx) % TOTAL_FRAMES;
    }

    /**
     * Menggeser frame animasi pohon ke frame berikutnya (looping 0..7).
     */
    public void update() {
        frameIdx = (frameIdx + 1) % TOTAL_FRAMES;
    }

    /**
     * Membandingkan koordinat Y pohon untuk keperluan depth sorting (z-ordering),
     * agar pohon di bagian bawah (depan) digambar di atas pohon di bagian atas (belakang).
     */
    @Override
    public int compareTo(Tree other) {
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
    public int getFrameIdx() {
        return frameIdx;
    }

    // Jumlah frame pada satu siklus animasi pohon
    public int getTotalFrames() {
        return TOTAL_FRAMES;
    }

    // Setter indeks frame animasi aktif (di-modulo totalFrames agar selalu dalam rentang valid)
    public void setFrameIdx(int frameIdx) {
        this.frameIdx = Math.abs(frameIdx) % TOTAL_FRAMES;
    }
}
