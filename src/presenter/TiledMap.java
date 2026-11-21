/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : TiledMap.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class untuk membaca dan mengelola peta permainan berformat
             Tiled (.tmj), tileset, efek animasi busa air (water foam),
             serta sprite pohon yang dianimasikan
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import javax.imageio.ImageIO;           // Untuk membaca file gambar tileset menjadi BufferedImage
import java.awt.Graphics2D;             // Kelas dasar grafis AWT untuk menggambar
import java.awt.image.BufferedImage;    // Tipe gambar yang bisa digambar ke canvas
import java.io.File;                    // Representasi file/folder
import java.nio.file.Files;             // Utilitas untuk membaca isi file .tmj
import java.nio.file.Paths;             // Membuat Path dari lokasi file .tmj
import java.util.ArrayList;             // Implementasi List
import java.util.Collections;           // Untuk sorting daftar sprite pohon
import java.util.HashSet;               // Menghindari duplikasi posisi pohon
import java.util.List;                  // Interface kumpulan data
import java.util.Set;                   // Interface himpunan unik
import java.util.regex.Matcher;         // Untuk mencocokkan pola regex
import java.util.regex.Pattern;         // Untuk menyusun pola regex

import model.GameConfig;                // Konfigurasi lokasi peta & folder aset

public class TiledMap {
    // Ukuran peta dalam satuan tile
    public int mapWidth, mapHeight;

    // Ukuran satu tile dalam satuan pixel
    public int tileWidth, tileHeight;

    // Struktur penyimpanan layer dan tileset
    private List<Layer> layers = new ArrayList<>();
    private List<Tileset> tilesets = new ArrayList<>();

    // Kumpulan sprite animasi (efek busa air & pohon)
    private List<WaterFoamSprite> waterFoamSprites = new ArrayList<>();
    private List<TreeSprite> treeSprites = new ArrayList<>();

    // Gambar sprite sheet busa air
    private BufferedImage waterFoamImage;

    // Counter tick untuk mengatur ritme animasi yang berbeda antara air dan pohon
    private int animTick = 0;

    /**
     * Class inner untuk menyimpan data satu layer peta.
     */
    public static class Layer {
        public String name;
        public int id;
        public int[] data;

        public Layer(String name, int id, int[] data) {
            this.name = name;
            this.id = id;
            this.data = data;
        }
    }

    /**
     * Class inner untuk menyimpan informasi satu tileset.
     */
    public static class Tileset {
        public int firstGid;               // GID pertama milik tileset ini
        public int columns;                // Jumlah kolom tile di dalam gambar tileset
        public BufferedImage image;        // Gambar tileset yang sudah dimuat
        public String name;                // Nama tileset
    }

    /**
     * Constructor : membaca file peta Tiled (.tmj), seluruh tileset,
     * serta mendeteksi efek air pinggiran dan sprite pohon.
     * Lokasi peta dan folder aset dibaca langsung dari GameConfig.
     */
    public TiledMap() {
        String tmjPath = GameConfig.get("game.map");
        String assetsBaseFolder = GameConfig.get("game.assets");

        try {
            // Membaca seluruh isi file .tmj sebagai teks
            String content = new String(Files.readAllBytes(Paths.get(tmjPath)));

            // Folder tempat file .tmj berada
            File tmjDir = new File(tmjPath).getParentFile();

            // 1. Ambil ukuran map & ukuran kotak
            mapWidth   = extractLastInt(content, "\"width\"\\s*:\\s*(\\d+)");
            mapHeight  = extractInt(content, "\"height\"\\s*:\\s*(\\d+)");
            tileWidth  = extractLastInt(content, "\"tilewidth\"\\s*:\\s*(\\d+)");
            tileHeight = extractLastInt(content, "\"tileheight\"\\s*:\\s*(\\d+)");

            // 2. Baca semua tileset
            String tilesetsBlock = extractBlock(content, "\"tilesets\"\\s*:\\s*\\[", "\\]");
            Matcher tsMatcher = Pattern.compile("\\{([^}]+)\\}").matcher(tilesetsBlock);

            while (tsMatcher.find()) {
                String obj = tsMatcher.group(1);
                Tileset ts = new Tileset();

                ts.firstGid = extractInt(obj, "\"firstgid\"\\s*:\\s*(\\d+)");
                ts.columns  = extractInt(obj, "\"columns\"\\s*:\\s*(\\d+)");
                ts.name     = extractString(obj, "\"name\"\\s*:\\s*\"([^\"]+)\"");

                Matcher imgM = Pattern.compile("\"image\"\\s*:\\s*\"([^\"]+)\"").matcher(obj);
                if (imgM.find()) {
                    String relPath = imgM.group(1).replace("\\/", "/");
                    File imgFile = new File(tmjDir, relPath);
                    if (!imgFile.exists()) {
                        imgFile = new File(assetsBaseFolder, relPath);
                    }
                    if (!imgFile.exists()) {
                        imgFile = new File(assetsBaseFolder, "image/" + relPath);
                    }

                    if (imgFile.exists()) {
                        ts.image = ImageIO.read(imgFile);
                    } else {
                        System.err.println("Gambar tileset tidak ditemukan: " + imgFile.getPath());
                    }
                }

                tilesets.add(ts);
            }

            // 3. Muat sprite sheet busa air (Water Foam.png)
            Tileset foamTs = findTilesetByName("Water Foam");
            if (foamTs != null && foamTs.image != null) {
                waterFoamImage = foamTs.image;
            } else {
                File foamFile = new File(tmjDir, "Terrain/Tileset/Water Foam.png");
                if (!foamFile.exists()) {
                    foamFile = new File(assetsBaseFolder, "image/Terrain/Tileset/Water Foam.png");
                }
                if (!foamFile.exists()) {
                    foamFile = new File(assetsBaseFolder, "Terrain/Tileset/Water Foam.png");
                }
                if (foamFile.exists()) {
                    waterFoamImage = ImageIO.read(foamFile);
                } else {
                    System.err.println("Water Foam sprite tidak ditemukan: " + foamFile.getPath());
                }
            }

            // 4. Baca semua layer secara berurutan beserta nama dan datanya
            String layersBlock = extractBlock(content, "\"layers\"\\s*:\\s*\\[", "\\]\\s*,\\s*\"next");
            if (layersBlock.isEmpty()) {
                layersBlock = extractBlock(content, "\"layers\"\\s*:\\s*\\[", "\\]");
            }

            Matcher layerObjMatcher = Pattern.compile("\\{([\\s\\S]*?)\\}(?=\\s*,\\s*\\{|\\s*$)").matcher(layersBlock);
            while (layerObjMatcher.find()) {
                String lBlock = layerObjMatcher.group(1);
                String lName = extractString(lBlock, "\"name\"\\s*:\\s*\"([^\"]+)\"");
                int lId = extractInt(lBlock, "\"id\"\\s*:\\s*(\\d+)");

                String dataStr = extractBlock(lBlock, "\"data\"\\s*:\\s*\\[", "\\]");
                if (!dataStr.isEmpty()) {
                    String[] nums = dataStr.split(",");
                    int[] layerData = new int[nums.length];
                    for (int i = 0; i < nums.length; i++) {
                        layerData[i] = Integer.parseInt(nums[i].trim());
                    }
                    layers.add(new Layer(lName, lId, layerData));
                }
            }

            // 5. Inisialisasi efek busa air berdasarkan layer "water foam"
            initWaterFoamSprites();

            // 6. Inisialisasi sprite pohon
            initTreeSprites();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Menginisialisasi sprite busa air berdasarkan layer "water foam".
     * Efek diletakkan pada setiap baris dan kolom yang memiliki value (> 0).
     * Jika value 0, maka tidak diletakkan efek water foam.
     */
    private void initWaterFoamSprites() {
        if (waterFoamImage == null) return;

        // Cari layer yang bernama "water foam" (case-insensitive)
        Layer foamLayer = findLayerByName("water foam");

        if (foamLayer != null) {
            // Telusuri setiap baris dan kolom pada layer "water foam"
            for (int r = 0; r < mapHeight; r++) {
                for (int c = 0; c < mapWidth; c++) {
                    int val = foamLayer.data[r * mapWidth + c] & 0x1FFFFFFF;

                    // Letakkan efek hanya pada baris dan kolom yang memiliki value (bukan 0)
                    if (val > 0) {
                        // Posisi sprite 96x96 di layar berpusat pada tile 32x32 (offset -32)
                        int screenX = c * tileWidth - 32;
                        int screenY = r * tileHeight - 32;

                        // Variasi frame awal agar gelombang bergerak dinamis
                        int initialFrame = (c * 3 + r * 5) % 16;
                        waterFoamSprites.add(new WaterFoamSprite(waterFoamImage, screenX, screenY, initialFrame));
                    }
                }
            }
        }
    }

    /**
     * Membaca posisi pohon dari layer Tree, Tile Layer 10, Tile Layer 11,
     * lalu menginstansiasi TreeSprite untuk setiap pohon di peta.
     */
    private void initTreeSprites() {
        // Ambil gambar tileset untuk Tree1, Tree2, Tree3, Tree4
        Tileset tsTree1 = findTilesetByName("Tree1");
        Tileset tsTree2 = findTilesetByName("Tree2");
        Tileset tsTree3 = findTilesetByName("Tree3");
        Tileset tsTree4 = findTilesetByName("Tree4");

        Set<String> registeredTrees = new HashSet<>();

        // Telusuri layer yang memuat pohon
        for (Layer layer : layers) {
            if (layer.name != null && (layer.name.equals("Tree") || layer.name.equals("Tile Layer 10") || layer.name.equals("Tile Layer 11"))) {
                for (int r = 0; r < mapHeight; r++) {
                    for (int c = 0; c < mapWidth; c++) {
                        int gid = layer.data[r * mapWidth + c] & 0x1FFFFFFF;

                        // Deteksi titik awal (top-left) setiap jenis pohon
                        String treeType = null;
                        BufferedImage treeImg = null;
                        int width = 96;
                        int height = 128;

                        if (tsTree1 != null && gid == tsTree1.firstGid) {
                            treeType = "Tree1";
                            treeImg = tsTree1.image;
                            height = 128;
                        } else if (tsTree2 != null && gid == tsTree2.firstGid) {
                            treeType = "Tree2";
                            treeImg = tsTree2.image;
                            height = 128;
                        } else if (tsTree3 != null && gid == tsTree3.firstGid) {
                            treeType = "Tree3";
                            treeImg = tsTree3.image;
                            height = 96;
                        } else if (tsTree4 != null && gid == tsTree4.firstGid) {
                            treeType = "Tree4";
                            treeImg = tsTree4.image;
                            height = 96;
                        }

                        if (treeType != null && treeImg != null) {
                            String key = treeType + "_" + c + "_" + r;
                            if (!registeredTrees.contains(key)) {
                                registeredTrees.add(key);

                                int screenX = c * tileWidth;
                                int screenY = r * tileHeight;
                                int initialFrame = (c + r) % 8;

                                treeSprites.add(new TreeSprite(treeType, treeImg, screenX, screenY, width, height, initialFrame));
                            }
                        }
                    }
                }
            }
        }

        // Urutkan pohon berdasarkan koordinat Y (depth sorting)
        Collections.sort(treeSprites);
    }

    /**
     * Memperbarui frame animasi untuk sprite air dan pohon.
     * Dipanggil berkala oleh timer pada GamePresenter.
     */
    public void updateAnimation() {
        animTick++;

        // Efek busa air diperbarui setiap tick untuk aliran gelombang yang halus
        for (WaterFoamSprite foam : waterFoamSprites) {
            foam.update();
        }

        // Efek goyangan pohon diperbarui setiap 2 tick agar goyangan dedaunan tampak lembut dan alami
        if (animTick % 2 == 0) {
            for (TreeSprite tree : treeSprites) {
                tree.update();
            }
        }
    }

    /**
     * Method untuk menggambar seluruh peta ke panel:
     * 1. Air dasar (Tile Layer 1)
     * 2. Efek busa air (Water Foam Sprite pada koordinat yang ditentukan layer "water foam")
     * 3. Daratan dan tangga (Ground & Ladders)
     * 4. Bangunan (Bulding & House)
     * 5. Sprite pohon beranimasi (Tree Sprites)
     *
     * @param g2d objek grafis yang dipakai untuk menggambar
     */
    public void draw(Graphics2D g2d) {
        // 1. Gambar layer dasar air (Tile Layer 1)
        if (!layers.isEmpty()) {
            drawTileLayer(g2d, layers.get(0));
        }

        // 2. Gambar efek sprite busa air
        for (WaterFoamSprite foam : waterFoamSprites) {
            foam.draw(g2d);
        }

        // 3. Gambar layer daratan, tangga, dan bangunan
        for (int i = 1; i < layers.size(); i++) {
            Layer layer = layers.get(i);
            String name = layer.name != null ? layer.name : "";

            // Abaikan layer "water foam" pada penggambaran tile standar karena sudah digambar sebagai sprite animasi
            if (name.trim().equalsIgnoreCase("water foam")) {
                continue;
            }

            // Layer pohon (Tree, Tile Layer 10, Tile Layer 11) ditangani khusus
            if (name.equals("Tree") || name.equals("Tile Layer 10") || name.equals("Tile Layer 11")) {
                // Pada layer "Tree", tetap gambar tile selain pohon (misalnya House3 GID 304..309)
                if (name.equals("Tree")) {
                    drawNonTreeTiles(g2d, layer);
                }
                continue;
            }

            // Gambar layer standar (daratan, tangga, bangunan)
            drawTileLayer(g2d, layer);
        }

        // 4. Gambar seluruh sprite pohon di atas daratan secara terurut kedalamannya
        for (TreeSprite tree : treeSprites) {
            tree.draw(g2d);
        }
    }

    /**
     * Menggambar satu layer tile biasa ke panel.
     */
    private void drawTileLayer(Graphics2D g2d, Layer layer) {
        int[] data = layer.data;
        for (int row = 0; row < mapHeight; row++) {
            for (int col = 0; col < mapWidth; col++) {
                int gid = data[row * mapWidth + col] & 0x1FFFFFFF;
                if (gid == 0) continue;

                Tileset ts = findTileset(gid);
                if (ts == null || ts.image == null) continue;

                int localId = gid - ts.firstGid;
                int srcX = (localId % ts.columns) * tileWidth;
                int srcY = (localId / ts.columns) * tileHeight;

                int destX = col * tileWidth;
                int destY = row * tileHeight;

                g2d.drawImage(
                    ts.image,
                    destX, destY, destX + tileWidth, destY + tileHeight,
                    srcX, srcY, srcX + tileWidth, srcY + tileHeight,
                    null
                );
            }
        }
    }

    /**
     * Menggambar tile pada layer pohon yang bukan merupakan pohon (misalnya bangunan House3).
     */
    private void drawNonTreeTiles(Graphics2D g2d, Layer layer) {
        int[] data = layer.data;
        for (int row = 0; row < mapHeight; row++) {
            for (int col = 0; col < mapWidth; col++) {
                int gid = data[row * mapWidth + col] & 0x1FFFFFFF;
                if (gid == 0) continue;

                // GID pohon dimulai dari 310 (Tree1); abaikan jika merupakan tile pohon
                if (gid >= 310) continue;

                Tileset ts = findTileset(gid);
                if (ts == null || ts.image == null) continue;

                int localId = gid - ts.firstGid;
                int srcX = (localId % ts.columns) * tileWidth;
                int srcY = (localId / ts.columns) * tileHeight;

                int destX = col * tileWidth;
                int destY = row * tileHeight;

                g2d.drawImage(
                    ts.image,
                    destX, destY, destX + tileWidth, destY + tileHeight,
                    srcX, srcY, srcX + tileWidth, srcY + tileHeight,
                    null
                );
            }
        }
    }

    /**
     * Mencari layer berdasarkan namanya (case-insensitive).
     */
    private Layer findLayerByName(String name) {
        for (Layer layer : layers) {
            if (layer.name != null && layer.name.trim().equalsIgnoreCase(name.trim())) {
                return layer;
            }
        }
        return null;
    }

    /**
     * Mencari tileset yang sesuai dengan GID tertentu.
     */
    private Tileset findTileset(int gid) {
        Tileset found = null;
        for (Tileset ts : tilesets) {
            if (gid >= ts.firstGid) found = ts;
            else break;
        }
        return found;
    }

    /**
     * Mencari tileset berdasarkan namanya (misal "Tree1", "Tree2", "Water Foam", dll).
     */
    private Tileset findTilesetByName(String name) {
        for (Tileset ts : tilesets) {
            if (ts.name != null && ts.name.equalsIgnoreCase(name)) {
                return ts;
            }
        }
        return null;
    }

    private int extractInt(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    private int extractLastInt(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int val = 0;
        while (m.find()) val = Integer.parseInt(m.group(1));
        return val;
    }

    private String extractString(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1) : "";
    }

    private String extractBlock(String text, String startRegex, String endRegex) {
        Matcher m = Pattern.compile(startRegex + "([\\s\\S]*?)" + endRegex).matcher(text);
        return m.find() ? m.group(1) : "";
    }

    // Getter lebar total area layar peta dalam satuan piksel
    public int getScreenWidth() {
        return mapWidth * tileWidth;
    }

    // Getter tinggi total area layar peta dalam satuan piksel
    public int getScreenHeight() {
        return mapHeight * tileHeight;
    }

    // Getter daftar seluruh objek sprite busa air yang aktif
    public List<WaterFoamSprite> getWaterFoamSprites() {
        return waterFoamSprites;
    }

    // Setter daftar objek sprite busa air
    public void setWaterFoamSprites(List<WaterFoamSprite> waterFoamSprites) {
        this.waterFoamSprites = waterFoamSprites;
    }

    // Getter daftar seluruh objek sprite pohon yang aktif
    public List<TreeSprite> getTreeSprites() {
        return treeSprites;
    }

    // Setter daftar objek sprite pohon
    public void setTreeSprites(List<TreeSprite> treeSprites) {
        this.treeSprites = treeSprites;
    }
}
