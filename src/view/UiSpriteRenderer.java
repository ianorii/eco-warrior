/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : UiSpriteRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Helper rendering UI untuk memuat dan menggambar aset sprite UI
             (panel 9-slice, bar/pita 3-slice, huruf logo, dan angka FontSet).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.GameConfig;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Kelas utilitas renderer komponen antarmuka (UI) berbasis sprite.
 * Menyediakan fungsi pemuatan gambar, pemanggangan (baking) panel 9-slice
 * dan bar/pita 3-slice ke dalam {@link BufferedImage}, serta penggambaran
 * huruf dan angka bitmap dari FontSet.
 */
public final class UiSpriteRenderer {
    private static final int NUMBER_LINE_HEIGHT = 257; // Tinggi baris acuan angka pada FontSet
    private static BufferedImage cachedCursorBorderSheet;
    private static BufferedImage cachedGlyphL;
    private static BufferedImage cachedGlyphLSource;
    private static final Rectangle GLYPH_L_BOUNDS = new Rectangle(0, 0, 115, 158);

    // Peta koordinat tight bounding box huruf A-Z dan angka 0-9 (+ - x) pada FontSet
    private static final Map<Character, Rectangle> LETTER_GLYPHS = createLetterGlyphMap();
    private static final Map<Character, GlyphMetric> NUMBER_GLYPHS = createNumberGlyphMap();

    /**
     * Struktur metrik satu glyph angka/simbol pada sprite sheet FontSet.
     */
    private static final class GlyphMetric {
        final int x, y, width, height, offsetY; // Koordinat, ukuran sumber, dan offset baseline vertikal

        /**
         * Constructor : menyimpan posisi serta dimensi glyph pada sprite sheet.
         *
         * @param x       koordinat X awal glyph di sprite sheet
         * @param y       koordinat Y awal glyph di sprite sheet
         * @param width   lebar glyph dalam piksel
         * @param height  tinggi glyph dalam piksel
         * @param offsetY pergeseran vertikal relatif terhadap garis atas baris angka
         */
        GlyphMetric(int x, int y, int width, int height, int offsetY) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.offsetY = offsetY;
        }
    }

    /**
     * Constructor privat untuk mencegah instansiasi kelas utilitas.
     */
    private UiSpriteRenderer() {
        // Utility class : tidak perlu diinstansiasi
    }

    /**
     * Memuat gambar dari path file secara aman.
     *
     * @param path lokasi file gambar
     * @return objek BufferedImage atau null jika gagal dimuat
     */
    public static BufferedImage loadImage(String path) {
        if (path == null || path.isBlank()) return null;
        try {
            return ImageIO.read(new File(path));
        } catch (Exception e) {
            System.err.println("Gagal memuat aset UI '" + path + "' : " + e.getMessage());
            return null;
        }
    }

    /**
     * Mengambil (dengan cache) sprite border panel kursor sudut (Cursor_04.png) dari GameConfig.
     */
    public static BufferedImage getCursorBorderImage() {
        if (cachedCursorBorderSheet == null) {
            cachedCursorBorderSheet = loadImage(
                GameConfig.get("game.cursorBorder", "assets/image/UI Elements/UI Elements/Cursors/Cursor_04.png")
            );
        }
        return cachedCursorBorderSheet;
    }

    /**
     * Menggambar border panel 4 sudut (dari Cursor_04.png 128x128) di sekeliling kotak target (x, y, width, height)
     * agar bagian yang sedang diarahkan oleh kursor mendapat sorotan bingkai sudut yang tajam.
     */
    public static void drawCornerBorder(Graphics2D g2d, BufferedImage borderSheet,
                                        int x, int y, int width, int height,
                                        float maxCornerScale, float alpha) {
        if (g2d == null || borderSheet == null || width <= 0 || height <= 0 || alpha <= 0f) return;

        // Potongan ketat ke-4 siku sudut pada Cursor_04.png (128x128): tiap siku berukuran 22x26
        int srcW = 22;
        int srcH = 26;
        int cw = Math.max(4, Math.min(Math.round(width * 0.44f), Math.round(srcW * maxCornerScale)));
        int ch = Math.max(4, Math.min(Math.round(height * 0.44f), Math.round(srcH * maxCornerScale)));

        Graphics2D cg = (Graphics2D) g2d.create();
        cg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if (alpha < 1.0f) {
            cg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        }

        // Kiri atas (3,3)-(25,29)
        cg.drawImage(borderSheet, x, y, x + cw, y + ch, 3, 3, 25, 29, null);
        // Kanan atas (103,3)-(125,29)
        cg.drawImage(borderSheet, x + width - cw, y, x + width, y + ch, 103, 3, 125, 29, null);
        // Kiri bawah (3,99)-(25,125)
        cg.drawImage(borderSheet, x, y + height - ch, x + cw, y + height, 3, 99, 25, 125, null);
        // Kanan bawah (103,99)-(125,125)
        cg.drawImage(borderSheet, x + width - cw, y + height - ch, x + width, y + height, 103, 99, 125, 125, null);

        cg.dispose();
    }

    /**
     * Merender panel 9-slice 7x7 tile (448x448) ke dalam satu BufferedImage utuh
     * agar bebas garis sambungan pada berbagai skala layar.
     *
     * @param sheet       sprite sheet sumber 7x7 tile
     * @param width       lebar gambar hasil
     * @param height      tinggi gambar hasil
     * @param borderScale faktor skala ketebalan bingkai tepi
     * @return gambar panel utuh, atau null jika parameter tidak valid
     */
    public static BufferedImage buildNineSlice7x7Image(BufferedImage sheet, int width, int height, float borderScale) {
        if (sheet == null || width <= 0 || height <= 0) return null;
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = out.createGraphics();
        drawNineSlice7x7(g2d, sheet, 0, 0, width, height, borderScale);
        g2d.dispose();
        return out;
    }

    /**
     * Merender panel/tombol 9-slice 5x5 tile (320x320) ke dalam satu BufferedImage utuh
     * agar bebas garis sambungan pada berbagai skala layar.
     *
     * @param sheet       sprite sheet sumber 5x5 tile
     * @param width       lebar gambar hasil
     * @param height      tinggi gambar hasil
     * @param borderScale faktor skala ketebalan bingkai tepi
     * @param padLeft     inset kiri area transparan pada sheet
     * @param padTop      inset atas area transparan pada sheet
     * @param padRight    inset kanan area transparan pada sheet
     * @param padBottom   inset bawah area transparan pada sheet
     * @return gambar panel/tombol utuh, atau null jika parameter tidak valid
     */
    public static BufferedImage buildNineSlice5x5Image(BufferedImage sheet, int width, int height,
                                                      float borderScale,
                                                      int padLeft, int padTop, int padRight, int padBottom) {
        if (sheet == null || width <= 0 || height <= 0) return null;
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = out.createGraphics();
        drawNineSlice5x5(g2d, sheet, 0, 0, width, height, borderScale, padLeft, padTop, padRight, padBottom);
        g2d.dispose();
        return out;
    }

    /**
     * Merender bar horizontal 3-slice ke dalam satu BufferedImage utuh.
     *
     * @param sheet  sprite sheet bar horizontal
     * @param width  lebar bar hasil
     * @param height tinggi bar hasil
     * @return gambar bar utuh, atau null jika parameter tidak valid
     */
    public static BufferedImage buildThreeSliceBarImage(BufferedImage sheet, int width, int height) {
        if (sheet == null || width <= 0 || height <= 0) return null;
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = out.createGraphics();
        drawThreeSliceBar(g2d, sheet, 0, 0, width, height);
        g2d.dispose();
        return out;
    }

    /**
     * Merender pita 3-slice dari BigRibbons.png (448x640) ke dalam satu BufferedImage utuh.
     *
     * @param sheet    gambar BigRibbons.png
     * @param colorRow indeks warna baris (0=Biru, 1=Merah, 2=Kuning, 3=Ungu, 4=Hitam)
     * @param width    lebar pita tujuan
     * @param height   tinggi pita tujuan
     * @return gambar pita utuh, atau null jika parameter tidak valid
     */
    public static BufferedImage buildThreeSliceRibbonImage(BufferedImage sheet, int colorRow, int width, int height) {
        if (sheet == null || width <= 0 || height <= 0) return null;
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = out.createGraphics();
        drawThreeSliceRibbon(g2d, sheet, colorRow, 0, 0, width, height);
        g2d.dispose();
        return out;
    }

    /**
     * Menggambar panel 9-slice dari sprite sheet berukuran 7x7 tile (448x448),
     * seperti WoodTable.png atau Banner.png.
     */
    public static void drawNineSlice7x7(Graphics2D g2d, BufferedImage sheet,
                                        int x, int y, int width, int height,
                                        float borderScale) {
        if (sheet == null || width <= 0 || height <= 0) return;

        // Batas dalam diberi inset 1px dari area transparan agar tidak memunculkan celah garis
        int[] sx = {40, 127, 193, 255, 321, 408};
        int[] sy = {40, 127, 193, 255, 321, 428};

        drawNineSliceGrid(g2d, sheet, x, y, width, height, sx, sy, borderScale);
    }

    /**
     * Menggambar panel/tombol 9-slice dari sprite sheet berukuran 5x5 tile (320x320),
     * seperti BigBlueButton, BigRedButton, atau SpecialPaper.
     */
    public static void drawNineSlice5x5(Graphics2D g2d, BufferedImage sheet,
                                        int x, int y, int width, int height,
                                        float borderScale,
                                        int padLeft, int padTop, int padRight, int padBottom) {
        if (sheet == null || width <= 0 || height <= 0) return;

        // Batas dalam diberi inset 1px dari area transparan agar tidak memunculkan celah garis
        int[] sx = {padLeft, 63, 129, 191, 257, 320 - padRight};
        int[] sy = {padTop, 63, 129, 191, 257, 320 - padBottom};

        drawNineSliceGrid(g2d, sheet, x, y, width, height, sx, sy, borderScale);
    }

    /**
     * Helper inti untuk menggambar 9 bagian (4 sudut, 4 sisi, 1 tengah) dari koordinat sumber.
     */
    private static void drawNineSliceGrid(Graphics2D g2d, BufferedImage sheet,
                                          int x, int y, int width, int height,
                                          int[] sx, int[] sy, float borderScale) {
        int leftW   = Math.max(1, Math.round((sx[1] - sx[0]) * borderScale));
        int rightW  = Math.max(1, Math.round((sx[5] - sx[4]) * borderScale));
        int topH    = Math.max(1, Math.round((sy[1] - sy[0]) * borderScale));
        int bottomH = Math.max(1, Math.round((sy[5] - sy[4]) * borderScale));

        // Cegah sudut saling menumpuk jika dimensi komponen lebih kecil dari total bingkai
        if (leftW + rightW > width) {
            float ratio = (float) width / (leftW + rightW);
            leftW = Math.round(leftW * ratio);
            rightW = width - leftW;
        }
        if (topH + bottomH > height) {
            float ratio = (float) height / (topH + bottomH);
            topH = Math.round(topH * ratio);
            bottomH = height - topH;
        }

        int[] dx = {x, x + leftW, x + width - rightW, x + width};
        int[] dy = {y, y + topH, y + height - bottomH, y + height};

        Object oldHint = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Baris 0: kiri-atas, tepi-atas, kanan-atas
        drawPart(g2d, sheet, dx[0], dy[0], dx[1], dy[1], sx[0], sy[0], sx[1], sy[1]);
        drawPart(g2d, sheet, dx[1], dy[0], dx[2], dy[1], sx[2], sy[0], sx[3], sy[1]);
        drawPart(g2d, sheet, dx[2], dy[0], dx[3], dy[1], sx[4], sy[0], sx[5], sy[1]);

        // Baris 1: tepi-kiri, isi tengah, tepi-kanan
        drawPart(g2d, sheet, dx[0], dy[1], dx[1], dy[2], sx[0], sy[2], sx[1], sy[3]);
        drawPart(g2d, sheet, dx[1], dy[1], dx[2], dy[2], sx[2], sy[2], sx[3], sy[3]);
        drawPart(g2d, sheet, dx[2], dy[1], dx[3], dy[2], sx[4], sy[2], sx[5], sy[3]);

        // Baris 2: kiri-bawah, tepi-bawah, kanan-bawah
        drawPart(g2d, sheet, dx[0], dy[2], dx[1], dy[3], sx[0], sy[4], sx[1], sy[5]);
        drawPart(g2d, sheet, dx[1], dy[2], dx[2], dy[3], sx[2], sy[4], sx[3], sy[5]);
        drawPart(g2d, sheet, dx[2], dy[2], dx[3], dy[3], sx[4], sy[4], sx[5], sy[5]);

        if (oldHint != null) {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    /**
     * Menggambar bar horizontal 3-slice (ujung kiri, tengah direntangkan, ujung kanan),
     * seperti BigBar_Base.png (320x64).
     */
    public static void drawThreeSliceBar(Graphics2D g2d, BufferedImage sheet,
                                         int x, int y, int width, int height) {
        if (sheet == null || width <= 0 || height <= 0) return;

        int srcY1 = 9;
        int srcY2 = 60;
        int leftSrcX1 = 40;
        int leftSrcX2 = 63;
        int midSrcX1 = 129;
        int midSrcX2 = 191;
        int rightSrcX1 = 257;
        int rightSrcX2 = 280;

        float scaleY = (float) height / (srcY2 - srcY1);
        int capW = Math.min(width / 2, Math.round((leftSrcX2 - leftSrcX1) * scaleY));

        Object oldHint = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        drawPart(g2d, sheet, x, y, x + capW, y + height, leftSrcX1, srcY1, leftSrcX2, srcY2);
        drawPart(g2d, sheet, x + capW, y, x + width - capW, y + height, midSrcX1, srcY1, midSrcX2, srcY2);
        drawPart(g2d, sheet, x + width - capW, y, x + width, y + height, rightSrcX1, srcY1, rightSrcX2, srcY2);

        if (oldHint != null) {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    /**
     * Menggambar pita dekoratif 3-slice dari BigRibbons.png (448x640).
     */
    public static void drawThreeSliceRibbon(Graphics2D g2d, BufferedImage sheet, int colorRow,
                                            int x, int y, int width, int height) {
        if (sheet == null || width <= 0 || height <= 0) return;

        int row = Math.max(0, Math.min(4, colorRow));
        int srcY1 = row * 128 + 20;
        int srcY2 = row * 128 + 123;
        int leftSrcX1 = 30;
        int leftSrcX2 = 127;
        int midSrcX1 = 193;
        int midSrcX2 = 255;
        int rightSrcX1 = 321;
        int rightSrcX2 = 417;

        float scaleY = (float) height / (srcY2 - srcY1);
        int leftW = Math.min(width / 3, Math.round((leftSrcX2 - leftSrcX1) * scaleY));
        int rightW = Math.min(width / 3, Math.round((rightSrcX2 - rightSrcX1) * scaleY));

        Object oldHint = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        drawPart(g2d, sheet, x, y, x + leftW, y + height, leftSrcX1, srcY1, leftSrcX2, srcY2);
        drawPart(g2d, sheet, x + leftW, y, x + width - rightW, y + height, midSrcX1, srcY1, midSrcX2, srcY2);
        drawPart(g2d, sheet, x + width - rightW, y, x + width, y + height, rightSrcX1, srcY1, rightSrcX2, srcY2);

        if (oldHint != null) {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    /**
     * Menggambar teks judul bergaya logo dari sprite sheet FontSet huruf secara rata tengah.
     */
    public static void drawBitmapText(Graphics2D g2d, BufferedImage fontSheet, String text,
                                      int centerX, int topY, int letterHeight, int spacing) {
        if (fontSheet == null || text == null || text.isEmpty()) return;

        String upper = text.toUpperCase();
        int spaceWidth = Math.max(8, Math.round(letterHeight * 0.42f));

        int totalWidth = 0;
        for (int i = 0; i < upper.length(); i++) {
            char ch = upper.charAt(i);
            if (ch == ' ') {
                totalWidth += spaceWidth;
            } else {
                Rectangle glyph = (ch == 'L') ? GLYPH_L_BOUNDS : LETTER_GLYPHS.get(ch);
                if (glyph != null) {
                    int gw = Math.round(glyph.width * ((float) letterHeight / glyph.height));
                    totalWidth += gw;
                }
            }
            if (i < upper.length() - 1) {
                totalWidth += spacing;
            }
        }

        Object oldHint = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int cursorX = centerX - (totalWidth / 2);
        for (int i = 0; i < upper.length(); i++) {
            char ch = upper.charAt(i);
            if (ch == ' ') {
                cursorX += spaceWidth + spacing;
                continue;
            }

            Rectangle glyph = (ch == 'L') ? GLYPH_L_BOUNDS : LETTER_GLYPHS.get(ch);
            if (glyph == null) continue;

            BufferedImage srcImg = (ch == 'L') ? getOrBuildLGlyph(fontSheet) : fontSheet;
            int gw = Math.round(glyph.width * ((float) letterHeight / glyph.height));

            // Gambar bayangan tipis di bawah huruf agar menyatu dengan latar gelap
            Composite oldComp = g2d.getComposite();
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            drawPart(
                g2d, srcImg,
                cursorX + 3, topY + 4, cursorX + gw + 3, topY + letterHeight + 4,
                glyph.x, glyph.y, glyph.x + glyph.width, glyph.y + glyph.height
            );
            g2d.setComposite(oldComp);

            drawPart(
                g2d, srcImg,
                cursorX, topY, cursorX + gw, topY + letterHeight,
                glyph.x, glyph.y, glyph.x + glyph.width, glyph.y + glyph.height
            );

            cursorX += gw + spacing;
        }

        if (oldHint != null) {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    /**
     * Menghitung lebar total rangkaian angka dari sprite sheet angka FontSet.
     */
    public static int measureBitmapNumberWidth(String text, int digitHeight, int spacing) {
        if (text == null || text.isEmpty()) return 0;
        float scale = (float) digitHeight / NUMBER_LINE_HEIGHT;
        int totalWidth = 0;
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            GlyphMetric m = NUMBER_GLYPHS.get(text.charAt(i));
            if (m == null) continue;
            if (count > 0) totalWidth += spacing;
            totalWidth += Math.max(1, Math.round(m.width * scale));
            count++;
        }
        return totalWidth;
    }

    /**
     * Menggambar angka (0-9, +, -, x) dari sprite sheet angka FontSet dimulai dari koordinat x kiri.
     *
     * @return lebar total angka yang tergambar (dalam piksel)
     */
    public static int drawBitmapNumber(Graphics2D g2d, BufferedImage numSheet, String text,
                                       int x, int topY, int digitHeight, int spacing) {
        if (numSheet == null || text == null || text.isEmpty()) return 0;

        float scale = (float) digitHeight / NUMBER_LINE_HEIGHT;
        Object oldHint = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int cursorX = x;
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            GlyphMetric m = NUMBER_GLYPHS.get(text.charAt(i));
            if (m == null) continue;

            if (count > 0) {
                cursorX += spacing;
            }
            int gw = Math.max(1, Math.round(m.width * scale));
            int gh = Math.max(1, Math.round(m.height * scale));
            int gy = topY + Math.round(m.offsetY * scale);

            // Bayangan tipis di bawah angka agar terbaca jelas di panel HUD
            Composite oldComp = g2d.getComposite();
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            drawPart(g2d, numSheet, cursorX + 1, gy + 2, cursorX + gw + 1, gy + gh + 2,
                m.x, m.y, m.x + m.width, m.y + m.height);
            g2d.setComposite(oldComp);

            drawPart(g2d, numSheet, cursorX, gy, cursorX + gw, gy + gh,
                m.x, m.y, m.x + m.width, m.y + m.height);

            cursorX += gw;
            count++;
        }

        if (oldHint != null) {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
        return cursorX - x;
    }

    /**
     * Mensintesis glyph huruf 'L' dari batang vertikal 'I' dan lengan bawah 'E'
     * karena sprite sheet FontSet tidak menyertakan huruf 'L'.
     */
    private static BufferedImage getOrBuildLGlyph(BufferedImage fontSheet) {
        if (cachedGlyphL != null && cachedGlyphLSource == fontSheet) {
            return cachedGlyphL;
        }
        Rectangle rI = LETTER_GLYPHS.get('I');
        Rectangle rE = LETTER_GLYPHS.get('E');
        BufferedImage out = new BufferedImage(GLYPH_L_BOUNDS.width, GLYPH_L_BOUNDS.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        if (rI != null) {
            g.drawImage(fontSheet, 0, 0, rI.width, rI.height,
                rI.x, rI.y, rI.x + rI.width, rI.y + rI.height, null);
        }
        if (rE != null) {
            int armX = 34;
            int armY = 114;
            g.drawImage(fontSheet, armX, armY, rE.width, rE.height,
                rE.x + armX, rE.y + armY, rE.x + rE.width, rE.y + rE.height, null);
        }
        g.dispose();
        cachedGlyphLSource = fontSheet;
        cachedGlyphL = out;
        return out;
    }

    /**
     * Menggambar satu potongan gambar dari koordinat sumber ke koordinat tujuan.
     */
    private static void drawPart(Graphics2D g2d, BufferedImage img,
                                 int dx1, int dy1, int dx2, int dy2,
                                 int sx1, int sy1, int sx2, int sy2) {
        if (dx2 <= dx1 || dy2 <= dy1 || sx2 <= sx1 || sy2 <= sy1) return;
        g2d.drawImage(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, null);
    }

    /**
     * Membangun peta koordinat tight bounding box huruf A-Z pada FontSet.
     */
    private static Map<Character, Rectangle> createLetterGlyphMap() {
        Map<Character, Rectangle> map = new HashMap<>();

        // Baris 1 FontSet (y: 56..219)
        map.put('A', new Rectangle(46, 56, 156, 160));
        map.put('B', new Rectangle(225, 56, 122, 163));
        map.put('C', new Rectangle(373, 58, 124, 161));
        map.put('D', new Rectangle(518, 56, 139, 163));
        map.put('E', new Rectangle(678, 59, 115, 158));
        map.put('F', new Rectangle(817, 56, 106, 163));
        map.put('G', new Rectangle(941, 56, 134, 163));
        map.put('H', new Rectangle(1093, 56, 141, 163));
        map.put('I', new Rectangle(1259, 59, 69, 158));

        // Baris 2 FontSet (y: 296..459, disesuaikan agar sejajar baseline)
        map.put('J', new Rectangle(51, 296, 110, 163));
        map.put('K', new Rectangle(191, 296, 141, 163));
        map.put('M', new Rectangle(356, 296, 195, 163));
        map.put('N', new Rectangle(572, 296, 141, 163));
        map.put('O', new Rectangle(732, 296, 138, 163));
        map.put('P', new Rectangle(892, 296, 120, 163));
        map.put('Q', new Rectangle(1032, 296, 149, 183));
        map.put('R', new Rectangle(1200, 296, 134, 162));

        // Baris 3 FontSet (y: 530..693)
        map.put('S', new Rectangle(60, 530, 111, 163));
        map.put('T', new Rectangle(203, 530, 131, 163));
        map.put('U', new Rectangle(365, 530, 133, 163));
        map.put('V', new Rectangle(520, 530, 148, 163));
        map.put('W', new Rectangle(682, 533, 182, 158));
        map.put('X', new Rectangle(878, 530, 143, 163));
        map.put('Y', new Rectangle(1038, 530, 138, 163));
        map.put('Z', new Rectangle(1197, 530, 124, 163));

        return map;
    }

    /**
     * Membangun peta koordinat angka 0-9 serta simbol +, -, x pada FontSet angka.
     */
    private static Map<Character, GlyphMetric> createNumberGlyphMap() {
        Map<Character, GlyphMetric> map = new HashMap<>();

        // Baris 1: 0 1 2 3 4 5 (y: 79..337)
        map.put('0', new GlyphMetric(45, 80, 165, 257, 1));
        map.put('1', new GlyphMetric(286, 82, 121, 250, 3));
        map.put('2', new GlyphMetric(491, 80, 166, 253, 1));
        map.put('3', new GlyphMetric(716, 80, 166, 257, 1));
        map.put('4', new GlyphMetric(940, 82, 177, 250, 3));
        map.put('5', new GlyphMetric(1170, 79, 161, 258, 0));

        // Baris 2: 6 7 8 9 + - x (y: 431..688)
        map.put('6', new GlyphMetric(46, 431, 164, 257, 0));
        map.put('7', new GlyphMetric(247, 436, 155, 248, 5));
        map.put('8', new GlyphMetric(437, 431, 158, 257, 0));
        map.put('9', new GlyphMetric(631, 431, 159, 256, 0));
        map.put('+', new GlyphMetric(825, 489, 152, 158, 50));
        map.put('-', new GlyphMetric(1012, 536, 123, 66, 96));
        map.put('x', new GlyphMetric(1171, 482, 160, 174, 42));

        return map;
    }
}
