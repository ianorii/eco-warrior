/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MapRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Renderer peta di sisi view. Memuat gambar tileset/sprite sheet
             dari path yang disediakan model TiledMap, lalu menggambar layer,
             sprite pohon, busa air, serta karakter ke Graphics2D.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.Character;
import model.Sheep;
import model.TiledMap;
import model.TiledMap.Layer;
import model.TiledMap.Tileset;
import model.Tree;
import model.Unit;
import model.VisualEffect;
import model.WaterFoam;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Renderer peta permainan pada sisi view.
 * Memuat gambar tileset, sprite sheet pohon, busa air, efek visual, domba, dan unit
 * dari path yang disediakan model {@link TiledMap}, lalu menggambar seluruh layer peta
 * dan menyatukan entitas dinamis menggunakan depth sorting berbasis posisi kaki.
 */
public class MapRenderer {
    // Tileset pohon yang sprite sheet-nya perlu di-cache per tipe
    private static final Set<String> TREE_TYPES = Set.of("Tree1", "Tree2", "Tree3", "Tree4");

    private final TiledMap map; // Model peta TiledMap yang sedang dirender

    // Cache gambar berdasarkan path agar tileset dan sprite karakter tidak dimuat berulang
    private final Map<String, BufferedImage> imageCache = new HashMap<>();
    private final Map<String, BufferedImage> treeImages = new HashMap<>();
    private BufferedImage waterFoamImage; // Sprite sheet animasi busa air di tepian laut

    /**
     * Constructor : menyimpan referensi model dan memuat seluruh gambar yang dibutuhkan.
     *
     * @param map model peta yang akan dirender
     */
    public MapRenderer(TiledMap map) {
        this.map = map;
        loadImages();
    }

    /**
     * Mengembalikan model peta yang dirender oleh objek ini.
     *
     * @return referensi objek TiledMap
     */
    public TiledMap getMap() {
        return map;
    }

    /**
     * Memuat seluruh gambar tileset, sprite sheet pohon, busa air, dan karakter.
     */
    private void loadImages() {
        if (map == null) return;

        for (Tileset ts : map.getTilesets()) {
            BufferedImage img = loadImage(ts.imagePath);
            if (img != null && ts.name != null && TREE_TYPES.contains(ts.name)) {
                treeImages.put(ts.name, img);
            }
        }

        waterFoamImage = loadImage(map.getWaterFoamImagePath());
    }

    /**
     * Memuat satu gambar dari file, memakai cache jika path sudah pernah dimuat.
     *
     * @param path lokasi file gambar relatif atau absolut
     * @return gambar BufferedImage yang dimuat, atau null jika gagal
     */
    private BufferedImage loadImage(String path) {
        if (path == null || path.isBlank()) return null;

        if (imageCache.containsKey(path)) {
            return imageCache.get(path);
        }

        try {
            BufferedImage img = ImageIO.read(new File(path));
            if (img == null) {
                System.err.println("Gambar tidak ditemukan/tidak valid: " + path);
            } else {
                imageCache.put(path, img);
            }
            return img;
        } catch (Exception e) {
            System.err.println("Gagal memuat gambar '" + path + "' : " + e.getMessage());
            return null;
        }
    }

    /**
     * Menggambar seluruh layer peta beserta unit RTS, domba, efek visual, dan pohon
     * dengan pengurutan kedalaman (depth sorting) terpadu agar tumpang tindih sprite akurat.
     *
     * @param g2d       objek grafis tujuan
     * @param units     daftar unit aktif (player &amp; musuh)
     * @param sheepList daftar domba yang aktif di arena
     * @param effects   daftar efek visual aktif
     */
    public void draw(Graphics2D g2d, List<Unit> units, List<Sheep> sheepList, List<VisualEffect> effects) {
        if (map == null) return;

        List<Layer> layers = map.getLayers();

        // Gambar layer dasar air (abaikan jika merupakan layer navigasi)
        if (!layers.isEmpty()) {
            Layer baseLayer = layers.get(0);
            if (!isNavOrCollisionLayer(baseLayer.name)) {
                drawTileLayer(g2d, baseLayer);
            }
        }

        for (WaterFoam foam : map.getWaterFoamSprites()) {
            SpriteRenderer.drawWaterFoam(g2d, foam, waterFoamImage);
        }

        // Gambar layer daratan, tangga, dan bangunan
        for (int i = 1; i < layers.size(); i++) {
            Layer layer = layers.get(i);
            String name = layer.name != null ? layer.name : "";

            if (name.trim().equalsIgnoreCase("water foam") || isNavOrCollisionLayer(name)) {
                continue;
            }
            if (name.equals("Tree") || name.equals("Tile Layer 10") || name.equals("Tile Layer 11")) {
                if (name.equals("Tree")) {
                    drawNonTreeTiles(g2d, layer);
                }
                continue;
            }
            drawTileLayer(g2d, layer);
        }

        // Unified depth sorting untuk unit, domba, efek, dan pohon agar urutan gambar akurat
        List<Tree> trees = map.getTreeSprites();
        List<RenderItem> items = new ArrayList<>();

        for (Tree tree : trees) {
            int bottomY = tree.getY() + tree.getHeight();
            items.add(RenderItem.forTree(bottomY, tree));
        }

        if (units != null) {
            for (Unit c : units) {
                if (c == null || !c.isAlive()) continue;
                preloadCharacterImages(c);
                int[] size = getCharacterBoundsSize(c);
                int footY = c.getY() + 64;

                if (!c.isAttacking()) {
                    items.add(RenderItem.forChar(footY, RenderItem.TIER_CHAR_NORMAL, footY, c));
                } else {
                    int minTreeY = findMinOccludingTreeY(trees, c.getX(), c.getY(), size[0], size[1], footY);
                    int sortY = footY;
                    // Dorong unit penyerang di atas unit diam/lari yang beririsan tanpa menembus pohon
                    for (Unit other : units) {
                        if (other == null || !other.isAlive() || other == c || other.isAttacking()) continue;
                        int[] oSize = getCharacterBoundsSize(other);
                        if (rectanglesOverlap(c.getX(), c.getY(), size[0], size[1], other.getX(), other.getY(), oSize[0], oSize[1])) {
                            int otherFootY = other.getY() + 64;
                            if (otherFootY > sortY && otherFootY <= minTreeY) {
                                sortY = otherFootY;
                            }
                        }
                    }
                    items.add(RenderItem.forChar(sortY, RenderItem.TIER_CHAR_ACTIVE, footY, c));
                }
            }
        }

        if (sheepList != null) {
            for (Sheep sheep : sheepList) {
                if (sheep == null || sheep.isGone()) continue;
                preloadSheepImages(sheep);
                items.add(RenderItem.forSheep(sheep.getFootY(), sheep));
            }
        }

        if (effects != null) {
            for (VisualEffect effect : effects) {
                if (effect == null || effect.isFinished()) continue;
                BufferedImage sheet = resolveEffectSheet(effect);
                int ew = (effect.getWidth() > 0) ? effect.getWidth() : (sheet != null && effect.getTotalFrames() > 0 ? sheet.getWidth() / effect.getTotalFrames() : 96);
                int eh = (effect.getHeight() > 0) ? effect.getHeight() : (sheet != null ? sheet.getHeight() : 96);
                int footY = effect.getFootY();
                int minTreeY = findMinOccludingTreeY(trees, effect.getX(), effect.getY(), ew, eh, footY);
                items.add(RenderItem.forEffect(minTreeY, footY, effect, sheet));
            }
        }

        items.sort(null);

        for (RenderItem item : items) {
            if (item.tier == RenderItem.TIER_TREE) {
                SpriteRenderer.drawTree(g2d, item.tree, treeImages.get(item.tree.getTreeType()));
            } else if (item.tier == RenderItem.TIER_EFFECT) {
                SpriteRenderer.drawEffect(g2d, item.effect, item.effectSheet);
            } else if (item.sheep != null) {
                drawSheep(g2d, item.sheep);
            } else {
                drawCharacter(g2d, item.character);
                if (item.character instanceof Unit) {
                    drawUnitHpIndicator(g2d, (Unit) item.character);
                }
            }
        }
    }

    /**
     * Memuat dan meng-cache sprite sheet milik efek visual bila belum terpasang pada modelnya.
     *
     * @param effect model efek visual yang sedang aktif
     * @return sprite sheet efek visual, atau null jika belum tersedia
     */
    private BufferedImage resolveEffectSheet(VisualEffect effect) {
        BufferedImage sheet = effect.getSpriteSheet();
        if (sheet == null && effect.getSpritePath() != null) {
            sheet = loadImage(effect.getSpritePath());
            if (sheet != null) {
                effect.setSpriteSheet(sheet);
            }
        }
        return sheet;
    }

    /**
     * Menghitung ukuran bounding box render karakter berdasarkan aksi aktif atau sprite sheet-nya.
     *
     * @param c model karakter yang dihitung dimensinya
     * @return array dua elemen {@code [lebar, tinggi]} dalam piksel
     */
    private int[] getCharacterBoundsSize(Character c) {
        BufferedImage sheet = c.getActiveSpriteSheet();
        Character.Action action = c.getCurrentAction();
        if (action != null && sheet != null) {
            return new int[]{action.getDestWidth(sheet), action.getDestHeight(sheet)};
        }
        int totalFrames = c.getTotalFrames();
        if (sheet != null && totalFrames > 0) {
            return new int[]{sheet.getWidth() / totalFrames, sheet.getHeight()};
        }
        return new int[]{96, 96};
    }

    /**
     * Mencari batas Y dasar pohon paling depan (nilai terkecil) yang berada di depan entitas
     * dan beririsan secara visual, agar unit/efek tidak digambar menembus kanopi pohon di depannya.
     *
     * @param trees       daftar pohon di peta
     * @param x           posisi X bounding box entitas
     * @param y           posisi Y bounding box entitas
     * @param w           lebar bounding box entitas
     * @param h           tinggi bounding box entitas
     * @param entityFootY koordinat Y dasar kaki entitas
     * @return nilai Y bawah pohon penghalang terdekat, atau {@code Integer.MAX_VALUE} jika tidak ada
     */
    private static int findMinOccludingTreeY(List<Tree> trees, int x, int y, int w, int h, int entityFootY) {
        int minTreeY = Integer.MAX_VALUE;
        for (Tree tree : trees) {
            int treeBottomY = tree.getY() + tree.getHeight();
            if (entityFootY <= treeBottomY && rectanglesOverlap(x, y, w, h, tree.getX(), tree.getY(), tree.getWidth(), tree.getHeight())) {
                if (treeBottomY < minTreeY) {
                    minTreeY = treeBottomY;
                }
            }
        }
        return minTreeY;
    }

    /**
     * Memeriksa apakah dua persegi panjang saling beririsan (AABB overlap).
     *
     * @param ax posisi X persegi A
     * @param ay posisi Y persegi A
     * @param aw lebar persegi A
     * @param ah tinggi persegi A
     * @param bx posisi X persegi B
     * @param by posisi Y persegi B
     * @param bw lebar persegi B
     * @param bh tinggi persegi B
     * @return true jika kedua persegi saling bertumpuk
     */
    private static boolean rectanglesOverlap(int ax, int ay, int aw, int ah, int bx, int by, int bw, int bh) {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by;
    }

    /**
     * Item pembungkus untuk pengurutan kedalaman (depth sorting) terpadu antara
     * karakter/unit, domba, efek visual, dan pohon sebelum digambar ke kanvas.
     */
    private static final class RenderItem implements Comparable<RenderItem> {
        static final int TIER_CHAR_NORMAL = 0; // Prioritas gambar unit/domba diam atau bergerak
        static final int TIER_CHAR_ACTIVE = 1; // Prioritas gambar unit yang sedang menyerang
        static final int TIER_EFFECT = 2;      // Prioritas gambar efek visual (ledakan/api/panah)
        static final int TIER_TREE = 3;        // Prioritas gambar pohon pada sortY yang sama

        final int sortY;                   // Kunci utama pengurutan kedalaman vertikal
        final int tier;                    // Lapisan prioritas jika sortY bernilai sama
        final int originalY;               // Koordinat Y kaki asli sebagai pemecah seri akhir
        final Character character;         // Referensi karakter/unit (jika item berupa unit)
        final Sheep sheep;                 // Referensi domba (jika item berupa domba)
        final VisualEffect effect;         // Referensi efek visual (jika item berupa efek)
        final BufferedImage effectSheet;   // Sprite sheet efek yang sudah di-resolve
        final Tree tree;                   // Referensi pohon (jika item berupa pohon)

        /**
         * Constructor privat untuk membentuk satu entri antrean render.
         */
        private RenderItem(int sortY, int tier, int originalY, Character character, Sheep sheep, VisualEffect effect, BufferedImage effectSheet, Tree tree) {
            this.sortY = sortY;
            this.tier = tier;
            this.originalY = originalY;
            this.character = character;
            this.sheep = sheep;
            this.effect = effect;
            this.effectSheet = effectSheet;
            this.tree = tree;
        }

        /**
         * Membuat item render untuk karakter/unit.
         */
        static RenderItem forChar(int sortY, int tier, int originalY, Character c) {
            return new RenderItem(sortY, tier, originalY, c, null, null, null, null);
        }

        /**
         * Membuat item render untuk domba.
         */
        static RenderItem forSheep(int sortY, Sheep s) {
            return new RenderItem(sortY, TIER_CHAR_NORMAL, sortY, null, s, null, null, null);
        }

        /**
         * Membuat item render untuk efek visual beserta sprite sheet-nya.
         */
        static RenderItem forEffect(int sortY, int originalY, VisualEffect e, BufferedImage sheet) {
            return new RenderItem(sortY, TIER_EFFECT, originalY, null, null, e, sheet, null);
        }

        /**
         * Membuat item render untuk objek pohon berdasarkan garis dasar batangnya.
         */
        static RenderItem forTree(int bottomY, Tree t) {
            return new RenderItem(bottomY, TIER_TREE, bottomY, null, null, null, null, t);
        }

        /**
         * Membandingkan urutan gambar dua item berdasarkan {@code sortY}, lalu {@code tier},
         * dan terakhir {@code originalY}.
         *
         * @param o item render pembanding
         * @return nilai negatif jika item ini digambar lebih dulu (di belakang)
         */
        @Override
        public int compareTo(RenderItem o) {
            if (this.sortY != o.sortY) return Integer.compare(this.sortY, o.sortY);
            if (this.tier != o.tier) return Integer.compare(this.tier, o.tier);
            return Integer.compare(this.originalY, o.originalY);
        }
    }

    /**
     * Memuat dan meng-cache sprite sheet milik domba.
     */
    private void preloadSheepImages(Sheep sheep) {
        if (sheep == null) return;
        if (sheep.getIdleSheet() == null && sheep.getIdleSpritePath() != null) {
            sheep.setIdleSheet(loadImage(sheep.getIdleSpritePath()));
        }
        if (sheep.getMoveSheet() == null && sheep.getMoveSpritePath() != null) {
            sheep.setMoveSheet(loadImage(sheep.getMoveSpritePath()));
        }
        if (sheep.getGrassSheet() == null && sheep.getGrassSpritePath() != null) {
            sheep.setGrassSheet(loadImage(sheep.getGrassSpritePath()));
        }
    }

    /**
     * Menggambar domba (64x64) serta indikator bar terbakar jika berstatus BURNING.
     */
    private void drawSheep(Graphics2D g2d, Sheep sheep) {
        if (sheep == null || sheep.isGone()) return;
        BufferedImage sheet = sheep.getActiveSpriteSheet();
        if (sheet == null) {
            preloadSheepImages(sheep);
            sheet = sheep.getActiveSpriteSheet();
        }
        int totalFrames = sheep.getTotalFrames();
        if (sheet != null && totalFrames > 0) {
            int frameWidth = sheet.getWidth() / totalFrames;
            int frameHeight = sheet.getHeight();
            SpriteRenderer.drawFrame(
                g2d, sheet,
                sheep.getFrameIdx(), 0,
                frameWidth, frameHeight,
                sheep.getX(), sheep.getY(),
                frameWidth, frameHeight,
                sheep.isFacingLeft()
            );
        }
        if (sheep.isBurning() && sheep.getMaxBurnDurationMs() > 0) {
            int barW = 26;
            int barH = 4;
            int bx = sheep.getX() + 19;
            int by = sheep.getY() + 12;
            double ratio = Math.max(0.0, Math.min(1.0, (double) sheep.getBurnTimerMs() / sheep.getMaxBurnDurationMs()));
            g2d.setColor(new Color(40, 20, 20, 190));
            g2d.fillRect(bx, by, barW, barH);
            g2d.setColor(new Color(255, 110, 30));
            g2d.fillRect(bx, by, (int) Math.round(barW * ratio), barH);
        }
    }

    /**
     * Menggambar bar HP ringkas di atas unit RTS saat HP berkurang atau unit musuh.
     */
    private void drawUnitHpIndicator(Graphics2D g2d, Unit unit) {
        if (unit == null || !unit.isAlive() || unit.getMaxHp() <= 0) return;
        if (unit.getHp() >= unit.getMaxHp()) return;

        int barW = 28;
        int barH = 4;
        int bx = unit.getX() + 34;
        int by = unit.getY() + 18;
        double ratio = Math.max(0.0, Math.min(1.0, (double) unit.getHp() / unit.getMaxHp()));

        g2d.setColor(new Color(25, 25, 25, 200));
        g2d.fillRect(bx, by, barW, barH);
        g2d.setColor(unit.getFaction() == model.Faction.PLAYER ? new Color(76, 175, 80) : new Color(229, 57, 53));
        g2d.fillRect(bx, by, (int) Math.round(barW * ratio), barH);
    }

    /**
     * Memuat dan meng-cache seluruh sprite sheet yang terdaftar pada objek karakter tertentu.
     *
     * @param character model karakter (Warrior, Archer, Monk, dll.)
     */
    public void preloadCharacterImages(Character character) {
        if (character == null) return;

        for (Character.Action action : character.getActions().values()) {
            if (action.getSpriteSheet() == null && action.getSpritePath() != null) {
                BufferedImage img = loadImage(action.getSpritePath());
                if (img != null) {
                    action.setSpriteSheet(img);
                }
            }
        }
    }

    /**
     * Menggambar karakter secara generik menggunakan CharacterRenderer.
     *
     * @param g2d       objek grafis tujuan
     * @param character state karakter yang akan digambar
     */
    public void drawCharacter(Graphics2D g2d, Character character) {
        if (character == null) return;

        BufferedImage sheet = character.getActiveSpriteSheet();
        if (sheet == null) {
            preloadCharacterImages(character);
            sheet = character.getActiveSpriteSheet();
        }
        if (sheet == null) {
            Character.Action idleAction = character.getAction("IDLE");
            if (idleAction != null) {
                sheet = idleAction.getSpriteSheet();
            }
        }
        CharacterRenderer.draw(g2d, character, sheet);
    }

    /**
     * Menggambar satu layer tile biasa.
     */
    private void drawTileLayer(Graphics2D g2d, Layer layer) {
        int[] data = layer.data;
        for (int row = 0; row < map.getMapHeight(); row++) {
            for (int col = 0; col < map.getMapWidth(); col++) {
                int gid = data[row * map.getMapWidth() + col] & 0x1FFFFFFF;
                if (gid == 0) continue;

                Tileset ts = findTileset(gid);
                BufferedImage img = getTilesetImage(ts);
                if (img == null) continue;

                drawTile(g2d, img, ts, gid, col, row);
            }
        }
    }

    /**
     * Menggambar tile pada layer pohon yang bukan merupakan pohon (misalnya House3).
     */
    private void drawNonTreeTiles(Graphics2D g2d, Layer layer) {
        int[] data = layer.data;
        for (int row = 0; row < map.getMapHeight(); row++) {
            for (int col = 0; col < map.getMapWidth(); col++) {
                int gid = data[row * map.getMapWidth() + col] & 0x1FFFFFFF;
                if (gid == 0) continue;

                // GID pohon dimulai dari 310 (Tree1); abaikan jika merupakan tile pohon
                if (gid >= 310) continue;

                Tileset ts = findTileset(gid);
                BufferedImage img = getTilesetImage(ts);
                if (img == null) continue;

                drawTile(g2d, img, ts, gid, col, row);
            }
        }
    }

    /**
     * Menggambar potongan tileset ke posisi tile pada layar.
     */
    private void drawTile(Graphics2D g2d, BufferedImage img, Tileset ts, int gid, int col, int row) {
        int localId = gid - ts.firstGid;
        int srcX = (localId % ts.columns) * map.getTileWidth();
        int srcY = (localId / ts.columns) * map.getTileHeight();

        int destX = col * map.getTileWidth();
        int destY = row * map.getTileHeight();

        g2d.drawImage(
            img,
            destX, destY, destX + map.getTileWidth(), destY + map.getTileHeight(),
            srcX, srcY, srcX + map.getTileWidth(), srcY + map.getTileHeight(),
            null
        );
    }

    /**
     * Mendapatkan gambar tileset dari cache berdasarkan path.
     */
    private BufferedImage getTilesetImage(Tileset ts) {
        if (ts == null || ts.imagePath == null) return null;
        return imageCache.get(ts.imagePath);
    }

    /**
     * Mencari tileset yang sesuai dengan GID tertentu.
     */
    private Tileset findTileset(int gid) {
        Tileset found = null;
        for (Tileset ts : map.getTilesets()) {
            if (gid >= ts.firstGid) found = ts;
            else break;
        }
        return found;
    }

    /**
     * Memeriksa apakah layer merupakan layer navigasi/collision (walkable, connect)
     * yang tidak perlu digambar dengan aset ke layar.
     */
    private boolean isNavOrCollisionLayer(String name) {
        if (name == null) return false;
        String s = name.trim().toLowerCase();
        return s.startsWith("walkab") || s.startsWith("connect");
    }
}
