/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CharacterRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Renderer karakter di sisi view. Menggambar frame animasi aktif
             dari sprite sheet ke posisi karakter di layar. Mendukung pembacaan
             terbalik dari kanan ke kiri untuk sprite sheet hadap kiri.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.Character;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public final class CharacterRenderer {

    private CharacterRenderer() {
        // Utility class : tidak perlu diinstansiasi
    }

    /**
     * Menggambar karakter dengan sprite sheet milik animasi yang sedang aktif.
     *
     * @param g2d       objek grafis tujuan
     * @param character state karakter yang akan digambar
     * @param sheet     sprite sheet untuk animasi aktif
     */
    public static void draw(Graphics2D g2d, Character character, BufferedImage sheet) {
        if (character == null || sheet == null) return;

        Character.Animation animation = character.getAnimation();
        boolean reversed = (animation != null && animation.isReversed());
        draw(g2d, character, sheet, reversed);
    }

    /**
     * Menggambar karakter dengan opsi arah pembacaan frame sprite.
     *
     * @param g2d       objek grafis tujuan
     * @param character state karakter yang akan digambar
     * @param sheet     sprite sheet yang akan digambar
     * @param reversed  true jika potongan frame dibaca dari kanan ke kiri
     */
    public static void draw(Graphics2D g2d, Character character, BufferedImage sheet, boolean reversed) {
        if (character == null || sheet == null) return;

        Character.Animation animation = character.getAnimation();
        int totalFrames = (animation != null) ? animation.getTotalFrames() : character.getTotalFrames();
        if (totalFrames <= 0) return;

        // Lebar frame dihitung dari lebar sprite sheet / jumlah frame animasi
        int frameWidth = sheet.getWidth() / totalFrames;
        int frameHeight = sheet.getHeight();

        int frameCol = character.getFrameIdx();
        // Balik urutan kolom untuk sprite sheet hasil mirror
        if (reversed) {
            frameCol = (totalFrames - 1) - frameCol;
        }

        SpriteRenderer.drawFrame(
            g2d, sheet,
            frameCol, 0,
            frameWidth, frameHeight,
            character.getX(), character.getY(),
            frameWidth, frameHeight
        );
    }
}
