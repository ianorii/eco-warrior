/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : TiledMap.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model peta permainan berformat Tiled (.tmj): layer, tileset,
             serta state sprite (busa air & pohon). Class ini hanya menyimpan
             data dan state animasi, tanpa detail rendering/Graphics2D.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.io.File;                    // Representasi file/folder
import java.nio.file.Files;             // Utilitas untuk membaca isi file .tmj
import java.nio.file.Paths;             // Membuat Path dari lokasi file .tmj
import java.util.ArrayList;             // Implementasi List
import java.util.Collections;           // Untuk sorting daftar pohon
import java.util.HashSet;               // Menghindari duplikasi posisi pohon
import java.util.List;                  // Interface kumpulan data
import java.util.Set;                   // Interface himpunan unik
import java.util.regex.Matcher;         // Untuk mencocokkan pola regex
import java.util.regex.Pattern;         // Untuk menyusun pola regex

public class TiledMap {
    // Ukuran peta dalam satuan tile
    public int mapWidth, mapHeight;

    // Ukuran satu tile dalam satuan piksel
    public int tileWidth, tileHeight;

    // Struktur penyimpanan layer dan tileset
    private List<Layer> layers = new ArrayList<>();
    private List<Tileset> tilesets = new ArrayList<>();

    // Kumpulan state sprite animasi (efek busa air & pohon)
    private List<WaterFoam> waterFoamSprites = new ArrayList<>();
    private List<Tree> treeSprites = new ArrayList<>();

    // Path gambar sprite sheet busa air (dimuat oleh renderer di view)
    private String waterFoamImagePath;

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
        public String name;                // Nama tileset
        public String imagePath;           // Lokasi gambar tileset (dibaca renderer)
    }

    /**
     * Constructor : membaca file peta Tiled (.tmj) dan seluruh metadata tileset,
     * lalu membangun state efek air pinggiran dan pohon.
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
                    File imgFile = resolveImageFile(tmjDir, assetsBaseFolder, relPath);

                    if (imgFile.exists()) {
                        // Model hanya menyimpan lokasi gambar; pemuatan gambar dilakukan view
                        ts.imagePath = imgFile.getPath();
                    } else {
                        System.err.println("Gambar tileset tidak ditemukan: " + imgFile.getPath());
                    }
                }

                tilesets.add(ts);
            }

            // 3. Tentukan path sprite sheet busa air (Water Foam.png)
            Tileset foamTs = findTilesetByName("Water Foam");
            if (foamTs != null && foamTs.imagePath != null) {
                waterFoamImagePath = foamTs.imagePath;
            } else {
                File foamFile = resolveWaterFoamFile(tmjDir, assetsBaseFolder);
                if (foamFile.exists()) {
                    waterFoamImagePath = foamFile.getPath();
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

            // 5. Inisialisasi state efek busa air berdasarkan layer "water foam"
            initWaterFoamSprites();

            // 6. Inisialisasi state sprite pohon
            initTreeSprites();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Mencari file gambar tileset secara relatif terhadap file .tmj,
     * dengan beberapa fallback ke folder aset.
     */
    private File resolveImageFile(File tmjDir, String assetsBaseFolder, String relPath) {
        File imgFile = new File(tmjDir, relPath);
        if (!imgFile.exists()) {
            imgFile = new File(assetsBaseFolder, relPath);
        }
        if (!imgFile.exists()) {
            imgFile = new File(assetsBaseFolder, "image/" + relPath);
        }
        return imgFile;
    }

    /**
     * Mencari file sprite sheet busa air dengan beberapa kemungkinan lokasi.
     */
    private File resolveWaterFoamFile(File tmjDir, String assetsBaseFolder) {
        File foamFile = new File(tmjDir, "Terrain/Tileset/Water Foam.png");
        if (!foamFile.exists()) {
            foamFile = new File(assetsBaseFolder, "image/Terrain/Tileset/Water Foam.png");
        }
        if (!foamFile.exists()) {
            foamFile = new File(assetsBaseFolder, "Terrain/Tileset/Water Foam.png");
        }
        return foamFile;
    }

    /**
     * Menginisialisasi state busa air berdasarkan layer "water foam".
     * Efek diletakkan pada setiap baris dan kolom yang memiliki value (> 0).
     * Jika value 0, maka tidak diletakkan efek water foam.
     */
    private void initWaterFoamSprites() {
        if (waterFoamImagePath == null) return;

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
                        int initialFrame = (c * 3 + r * 5) % WaterFoam.TOTAL_FRAMES;
                        waterFoamSprites.add(new WaterFoam(screenX, screenY, initialFrame));
                    }
                }
            }
        }
    }

    /**
     * Membaca posisi pohon dari layer Tree, Tile Layer 10, Tile Layer 11,
     * lalu membuat state Tree untuk setiap pohon di peta.
     */
    private void initTreeSprites() {
        // Ambil metadata tileset untuk Tree1, Tree2, Tree3, Tree4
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
                        int width = 96;
                        int height = 128;

                        if (isTreeStart(tsTree1, gid)) {
                            treeType = "Tree1";
                            height = 128;
                        } else if (isTreeStart(tsTree2, gid)) {
                            treeType = "Tree2";
                            height = 128;
                        } else if (isTreeStart(tsTree3, gid)) {
                            treeType = "Tree3";
                            height = 96;
                        } else if (isTreeStart(tsTree4, gid)) {
                            treeType = "Tree4";
                            height = 96;
                        }

                        if (treeType != null) {
                            String key = treeType + "_" + c + "_" + r;
                            if (!registeredTrees.contains(key)) {
                                registeredTrees.add(key);

                                int screenX = c * tileWidth;
                                int screenY = r * tileHeight;
                                int initialFrame = (c + r) % Tree.TOTAL_FRAMES;

                                treeSprites.add(new Tree(treeType, screenX, screenY, width, height, initialFrame));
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
     * Mengecek apakah GID tertentu adalah tile awal dari sebuah tileset pohon.
     */
    private boolean isTreeStart(Tileset tileset, int gid) {
        return tileset != null && tileset.imagePath != null && gid == tileset.firstGid;
    }

    /**
     * Memperbarui frame animasi untuk sprite air dan pohon.
     * Dipanggil berkala oleh timer pada GamePresenter.
     */
    public void updateAnimation() {
        animTick++;

        // Efek busa air diperbarui setiap tick untuk aliran gelombang yang halus
        for (WaterFoam foam : waterFoamSprites) {
            foam.update();
        }

        // Efek goyangan pohon diperbarui setiap 2 tick agar goyangan dedaunan tampak lembut dan alami
        if (animTick % 2 == 0) {
            for (Tree tree : treeSprites) {
                tree.update();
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

    // Getter lebar peta dalam satuan tile
    public int getMapWidth() {
        return mapWidth;
    }

    // Getter tinggi peta dalam satuan tile
    public int getMapHeight() {
        return mapHeight;
    }

    // Getter ukuran satu tile (piksel)
    public int getTileWidth() {
        return tileWidth;
    }

    // Getter ukuran satu tile (piksel)
    public int getTileHeight() {
        return tileHeight;
    }

    // Getter daftar layer peta
    public List<Layer> getLayers() {
        return layers;
    }

    // Getter daftar tileset (metadata + path gambar)
    public List<Tileset> getTilesets() {
        return tilesets;
    }

    // Getter path sprite sheet busa air
    public String getWaterFoamImagePath() {
        return waterFoamImagePath;
    }

    // Getter daftar state sprite busa air yang aktif
    public List<WaterFoam> getWaterFoamSprites() {
        return waterFoamSprites;
    }

    // Setter daftar state sprite busa air
    public void setWaterFoamSprites(List<WaterFoam> waterFoamSprites) {
        this.waterFoamSprites = waterFoamSprites;
    }

    // Getter daftar state sprite pohon yang aktif
    public List<Tree> getTreeSprites() {
        return treeSprites;
    }

    // Setter daftar state sprite pohon
    public void setTreeSprites(List<Tree> treeSprites) {
        this.treeSprites = treeSprites;
    }
}
