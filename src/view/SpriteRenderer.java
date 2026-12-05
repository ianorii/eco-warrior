/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SpriteRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Helper rendering untuk menggambar satu frame sprite dari
             sprite sheet ke Graphics2D. Ukuran frame dihitung dari dimensi
             gambar asli, bukan konstanta di view.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.Tree;
import model.VisualEffect;
import model.WaterFoam;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Kelas utilitas renderer sprite dasar pada sisi view.
 * Menyediakan helper statis untuk menggambar frame sprite sheet, busa air,
 * pohon, dan efek visual (termasuk rotasi dan mirror horizontal).
 */
public final class SpriteRenderer {

    /**
     * Constructor privat untuk mencegah instansiasi kelas utilitas.
     */
    private SpriteRenderer() {
        // Utility class : tidak perlu diinstansiasi
    }

    /**
     * Menggambar satu potongan frame dari sprite sheet.
     *
     * @param g2d         objek grafis tujuan
     * @param sheet       sprite sheet sumber
     * @param col         indeks kolom frame
     * @param row         indeks baris frame
     * @param frameWidth  lebar satu frame di sheet
     * @param frameHeight tinggi satu frame di sheet
     * @param destX       posisi X tujuan di layar
     * @param destY       posisi Y tujuan di layar
     * @param destWidth   lebar gambar tujuan
     * @param destHeight  tinggi gambar tujuan
     */
    public static void drawFrame(Graphics2D g2d, BufferedImage sheet,
                                 int col, int row,
                                 int frameWidth, int frameHeight,
                                 int destX, int destY,
                                 int destWidth, int destHeight) {
        drawFrame(g2d, sheet, col, row, frameWidth, frameHeight, destX, destY, destWidth, destHeight, false);
    }

    /**
     * Menggambar satu potongan frame dari sprite sheet dengan opsi mirror horizontal.
     *
     * @param g2d            objek grafis tujuan
     * @param sheet          sprite sheet sumber
     * @param col            indeks kolom frame
     * @param row            indeks baris frame
     * @param frameWidth     lebar satu frame di sheet
     * @param frameHeight    tinggi satu frame di sheet
     * @param destX          posisi X tujuan di layar
     * @param destY          posisi Y tujuan di layar
     * @param destWidth      lebar gambar tujuan
     * @param destHeight     tinggi gambar tujuan
     * @param flipHorizontal true jika gambar dibalik secara horizontal (mirror hadap kiri)
     */
    public static void drawFrame(Graphics2D g2d, BufferedImage sheet,
                                 int col, int row,
                                 int frameWidth, int frameHeight,
                                 int destX, int destY,
                                 int destWidth, int destHeight,
                                 boolean flipHorizontal) {
        if (sheet == null || frameWidth <= 0 || frameHeight <= 0) return;

        int srcX = col * frameWidth;
        int srcY = row * frameHeight;

        if (flipHorizontal) {
            g2d.drawImage(
                sheet,
                destX + destWidth, destY, destX, destY + destHeight,
                srcX, srcY, srcX + frameWidth, srcY + frameHeight,
                null
            );
        } else {
            g2d.drawImage(
                sheet,
                destX, destY, destX + destWidth, destY + destHeight,
                srcX, srcY, srcX + frameWidth, srcY + frameHeight,
                null
            );
        }
    }

    /**
     * Menggambar frame aktif busa air ke canvas.
     *
     * @param g2d   objek grafis tujuan
     * @param foam  state busa air yang akan digambar
     * @param sheet sprite sheet busa air (semua frame berjajar horizontal)
     */
    public static void drawWaterFoam(Graphics2D g2d, WaterFoam foam, BufferedImage sheet) {
        if (sheet == null || foam == null) return;

        int totalFrames = foam.getTotalFrames();
        if (totalFrames <= 0) return;

        // Lebar frame didapat dari lebar file gambar dibagi jumlah frame
        int frameWidth = sheet.getWidth() / totalFrames;
        int frameHeight = sheet.getHeight();

        drawFrame(
            g2d, sheet,
            foam.getFrameIdx(), 0,
            frameWidth, frameHeight,
            foam.getX(), foam.getY(), foam.getWidth(), foam.getHeight()
        );
    }

    /**
     * Menggambar frame aktif pohon ke canvas.
     *
     * @param g2d   objek grafis tujuan
     * @param tree  state pohon yang akan digambar
     * @param sheet sprite sheet pohon (semua frame berjajar horizontal)
     */
    public static void drawTree(Graphics2D g2d, Tree tree, BufferedImage sheet) {
        if (sheet == null || tree == null) return;

        int totalFrames = tree.getTotalFrames();
        if (totalFrames <= 0) return;

        // Lebar frame didapat dari lebar file gambar dibagi jumlah frame
        int frameWidth = sheet.getWidth() / totalFrames;
        int frameHeight = sheet.getHeight();

        drawFrame(
            g2d, sheet,
            tree.getFrameIdx(), 0,
            frameWidth, frameHeight,
            tree.getX(), tree.getY(), tree.getWidth(), tree.getHeight()
        );
    }

    /**
     * Menggambar frame aktif efek visual ke canvas dengan dukungan mirror horizontal.
     *
     * @param g2d    objek grafis tujuan
     * @param effect state efek visual yang akan digambar
     * @param sheet  sprite sheet efek visual (semua frame berjajar horizontal)
     */
    public static void drawEffect(Graphics2D g2d, VisualEffect effect, BufferedImage sheet) {
        if (sheet == null || effect == null || effect.isFinished()) return;

        int totalFrames = effect.getTotalFrames();
        if (totalFrames <= 0) return;

        int frameWidth = sheet.getWidth() / totalFrames;
        int frameHeight = sheet.getHeight();
        int destWidth = (effect.getWidth() > 0) ? effect.getWidth() : frameWidth;
        int destHeight = (effect.getHeight() > 0) ? effect.getHeight() : frameHeight;

        double rotation = effect.getRotationRad();
        if (rotation != 0.0) {
            AffineTransform originalTransform = g2d.getTransform();
            double cx = effect.getX() + destWidth / 2.0;
            double cy = effect.getY() + destHeight / 2.0;
            g2d.rotate(rotation, cx, cy);
            drawFrame(
                g2d, sheet,
                effect.getFrameIdx(), 0,
                frameWidth, frameHeight,
                effect.getX(), effect.getY(), destWidth, destHeight,
                effect.isFacingLeft()
            );
            g2d.setTransform(originalTransform);
        } else {
            drawFrame(
                g2d, sheet,
                effect.getFrameIdx(), 0,
                frameWidth, frameHeight,
                effect.getX(), effect.getY(), destWidth, destHeight,
                effect.isFacingLeft()
            );
        }
    }
}
