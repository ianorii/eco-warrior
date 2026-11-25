/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CharacterRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Renderer karakter di sisi view. Menggambar frame animasi aktif
             dari sprite sheet ke posisi karakter di layar. Mendukung mirroring
             horizontal otomatis saat karakter menghadap ke kiri.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.Character;

import java.awt.AlphaComposite;
import java.awt.Composite;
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

        boolean flipHorizontal = character.isFacingLeft();
        draw(g2d, character, sheet, flipHorizontal);
    }

    /**
     * Menggambar karakter dengan opsi arah hadap mirror horizontal.
     *
     * @param g2d            objek grafis tujuan
     * @param character      state karakter yang akan digambar
     * @param sheet          sprite sheet yang akan digambar
     * @param flipHorizontal true jika gambar dibalik secara horizontal (menghadap ke kiri)
     */
    public static void draw(Graphics2D g2d, Character character, BufferedImage sheet, boolean flipHorizontal) {
        if (character == null || sheet == null) return;

        int totalFrames = character.getTotalFrames();
        if (totalFrames <= 0) return;

        // Lebar frame dihitung dari lebar sprite sheet / jumlah frame animasi
        int frameWidth = sheet.getWidth() / totalFrames;
        int frameHeight = sheet.getHeight();

        int frameCol = character.getFrameIdx();

        Composite originalComposite = null;
        if (character.isBlinkPhase()) {
            originalComposite = g2d.getComposite();
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
        }

        SpriteRenderer.drawFrame(
            g2d, sheet,
            frameCol, 0,
            frameWidth, frameHeight,
            character.getX(), character.getY(),
            frameWidth, frameHeight,
            flipHorizontal
        );

        if (originalComposite != null) {
            g2d.setComposite(originalComposite);
        }
    }
}
