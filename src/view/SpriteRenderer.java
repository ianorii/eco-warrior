/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SpriteRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Helper rendering untuk menggambar satu sprite (pohon atau busa
             air) dari state model ke Graphics2D. Detail frame sprite sheet
             menjadi tanggung jawab view.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.Tree;
import model.WaterFoam;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public final class SpriteRenderer {
    private static final int WATER_FOAM_FRAME_SIZE = 96;   // Ukuran satu frame busa air
    private static final int TREE_FRAME_WIDTH = 96;        // Lebar satu frame pohon

    private SpriteRenderer() {
        // Utility class : tidak perlu diinstansiasi
    }

    /**
     * Menggambar frame aktif busa air ke canvas.
     *
     * @param g2d   objek grafis tujuan
     * @param foam  state busa air yang akan digambar
     * @param sheet sprite sheet busa air (16 frame horizontal)
     */
    public static void drawWaterFoam(Graphics2D g2d, WaterFoam foam, BufferedImage sheet) {
        if (sheet == null || foam == null) return;

        int srcX = foam.getFrameIndex() * WATER_FOAM_FRAME_SIZE;

        g2d.drawImage(
            sheet,
            foam.getX(), foam.getY(), foam.getX() + foam.getWidth(), foam.getY() + foam.getHeight(),
            srcX, 0, srcX + WATER_FOAM_FRAME_SIZE, WATER_FOAM_FRAME_SIZE,
            null
        );
    }

    /**
     * Menggambar frame aktif pohon ke canvas.
     *
     * @param g2d   objek grafis tujuan
     * @param tree  state pohon yang akan digambar
     * @param sheet sprite sheet pohon (8 frame horizontal)
     */
    public static void drawTree(Graphics2D g2d, Tree tree, BufferedImage sheet) {
        if (sheet == null || tree == null) return;

        int srcX = tree.getFrameIndex() * TREE_FRAME_WIDTH;

        g2d.drawImage(
            sheet,
            tree.getX(), tree.getY(), tree.getX() + tree.getWidth(), tree.getY() + tree.getHeight(),
            srcX, 0, srcX + TREE_FRAME_WIDTH, tree.getHeight(),
            null
        );
    }
}
