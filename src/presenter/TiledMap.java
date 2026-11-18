/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : TiledMap.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class untuk membaca dan menggambar peta permainan
             berformat Tiled (.tmj) beserta tileset-nya
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import javax.imageio.ImageIO;           // Untuk membaca file gambar tileset menjadi BufferedImage
import java.awt.*;                      // Kelas dasar grafis AWT, dipakai untuk Graphics2D
import java.awt.image.BufferedImage;    // Tipe gambar yang bisa digambar ke panel
import java.io.File;                    // Representasi file/folder untuk mencari gambar tileset
import java.nio.file.Files;             // Utilitas untuk membaca seluruh isi file .tmj
import java.nio.file.Paths;             // Membuat Path dari lokasi file .tmj
import java.util.ArrayList;             // Implementasi List untuk menampung layer dan tileset
import java.util.List;                  // Interface kumpulan data untuk layers dan tilesets
import java.util.regex.Matcher;         // Untuk mencocokkan pola regex pada isi file .tmj
import java.util.regex.Pattern;         // Untuk menyusun pola regex

public class TiledMap {
    // Ukuran peta dalam satuan tile
    public int mapWidth, mapHeight;

    // Ukuran satu tile dalam satuan pixel
    public int tileWidth, tileHeight;

    private List<int[]> layers = new ArrayList<>();        // Data tile setiap layer (GID per posisi)
    private List<Tileset> tilesets = new ArrayList<>();     // Daftar tileset (gambar) yang dipakai peta

    /**
     * Class inner untuk menyimpan informasi satu tileset.
     */
    private static class Tileset {
        int firstGid;               // GID pertama milik tileset ini
        int columns;                // Jumlah kolom tile di dalam gambar tileset
        BufferedImage image;        // Gambar tileset yang sudah dimuat
    }

    /**
     * Constructor : membaca file peta Tiled (.tmj) dan seluruh tileset-nya.
     *
     * @param tmjPath           lokasi file .tmj
     * @param assetsBaseFolder  folder cadangan jika gambar tileset tidak ditemukan
     *                          secara relatif terhadap file .tmj
     */
    public TiledMap(String tmjPath, String assetsBaseFolder) {
        try {
            // Membaca seluruh isi file .tmj sebagai teks
            String content = new String(Files.readAllBytes(Paths.get(tmjPath)));

            // Folder tempat file .tmj berada, dipakai untuk mencari gambar tileset
            File tmjDir = new File(tmjPath).getParentFile();

            // 1. Ambil ukuran map & ukuran kotak dari bagian bawah JSON
            mapWidth   = extractLastInt(content, "\"width\"\\s*:\\s*(\\d+)");
            mapHeight  = extractInt(content, "\"height\"\\s*:\\s*(\\d+)");
            tileWidth  = extractLastInt(content, "\"tilewidth\"\\s*:\\s*(\\d+)");
            tileHeight = extractLastInt(content, "\"tileheight\"\\s*:\\s*(\\d+)");

            // 2. Baca semua tileset (14 gambar) beserta firstgid & columns-nya
            String tilesetsBlock = extractBlock(content, "\"tilesets\"\\s*:\\s*\\[", "\\]");
            Matcher tsMatcher = Pattern.compile("\\{([^}]+)\\}").matcher(tilesetsBlock);

            while (tsMatcher.find()) {
                String obj = tsMatcher.group(1);
                Tileset ts = new Tileset();

                // Mengambil GID awal dan jumlah kolom tileset
                ts.firstGid = extractInt(obj, "\"firstgid\"\\s*:\\s*(\\d+)");
                ts.columns  = extractInt(obj, "\"columns\"\\s*:\\s*(\\d+)");

                // Mengambil path gambar tileset
                Matcher imgM = Pattern.compile("\"image\"\\s*:\\s*\"([^\"]+)\"").matcher(obj);

                if (imgM.find()) {
                    // Normalisasi separator path (\/ menjadi /)
                    String relPath = imgM.group(1).replace("\\/", "/");

                    // Cari relatif terhadap folder tempat file .tmj berada,
                    // atau fallback ke assetsBaseFolder
                    File imgFile = new File(tmjDir, relPath);
                    if (!imgFile.exists()) {
                        imgFile = new File(assetsBaseFolder, relPath);
                    }

                    // Memuat gambar tileset jika file ditemukan
                    if (imgFile.exists()) {
                        ts.image = ImageIO.read(imgFile);
                    } else {
                        System.err.println("Gambar tidak ditemukan: " + imgFile.getPath());
                    }
                }

                tilesets.add(ts);
            }

            // 3. Baca semua layer secara berurutan dari bawah ke atas (Tile Layer 1 -> Tile Layer 11)
            Matcher dataMatcher = Pattern.compile("\"data\"\\s*:\\s*\\[([^\\]]+)\\]").matcher(content);

            while (dataMatcher.find()) {
                // Memecah deretan angka GID menjadi array
                String[] nums = dataMatcher.group(1).split(",");
                int[] layerData = new int[nums.length];

                // Mengubah setiap teks angka menjadi int
                for (int i = 0; i < nums.length; i++) {
                    layerData[i] = Integer.parseInt(nums[i].trim());
                }

                layers.add(layerData);
            }

        } catch (Exception e) {
            // Menampilkan error jika file peta gagal dibaca atau formatnya tidak sesuai
            e.printStackTrace();
        }
    }

    /**
     * Method untuk menggambar seluruh layer peta ke JPanel.
     *
     * @param g2d objek grafis yang dipakai untuk menggambar
     */
    public void draw(Graphics2D g2d) {
        // Menggambar layer satu per satu, dari layer paling bawah
        for (int[] layer : layers) {
            // Menelusuri setiap baris dan kolom tile pada peta
            for (int row = 0; row < mapHeight; row++) {
                for (int col = 0; col < mapWidth; col++) {

                    // Mengambil GID dan membuang flag flip/rotate Tiled
                    int gid = layer[row * mapWidth + col] & 0x1FFFFFFF;

                    // GID 0 berarti tidak ada tile pada posisi tersebut
                    if (gid == 0) continue;

                    // Menentukan tileset yang memiliki GID tersebut
                    Tileset ts = findTileset(gid);
                    if (ts == null || ts.image == null) continue;

                    // Posisi tile di dalam gambar tileset
                    int localId = gid - ts.firstGid;
                    int srcX = (localId % ts.columns) * tileWidth;
                    int srcY = (localId / ts.columns) * tileHeight;

                    // Posisi tile pada layar
                    int destX = col * tileWidth;
                    int destY = row * tileHeight;

                    // Menggambar potongan gambar tileset ke posisi tujuan
                    g2d.drawImage(
                        ts.image,
                        destX, destY, destX + tileWidth, destY + tileHeight,
                        srcX, srcY, srcX + tileWidth, srcY + tileHeight,
                        null
                    );
                }
            }
        }
    }

    /**
     * Mencari tileset yang sesuai dengan GID tertentu.
     *
     * @param gid GID tile pada data layer
     * @return tileset yang cocok, atau null jika tidak ada
     */
    private Tileset findTileset(int gid) {
        Tileset found = null;

        // Tileset diurutkan berdasarkan firstGid, ambil yang terakhir masih <= gid
        for (Tileset ts : tilesets) {
            if (gid >= ts.firstGid) found = ts;
            else break;
        }

        return found;
    }

    /**
     * Mengambil angka pertama yang cocok dengan regex pada teks.
     *
     * @param text  teks sumber
     * @param regex pola yang dicari
     * @return angka hasil pencocokan, atau 0 jika tidak ditemukan
     */
    private int extractInt(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /**
     * Mengambil angka terakhir yang cocok dengan regex pada teks.
     * Dipakai karena "width"/"tilewidth" muncul juga pada tileset.
     *
     * @param text  teks sumber
     * @param regex pola yang dicari
     * @return angka hasil pencocokan terakhir, atau 0 jika tidak ditemukan
     */
    private int extractLastInt(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int val = 0;

        while (m.find()) val = Integer.parseInt(m.group(1));

        return val;
    }

    /**
     * Mengambil potongan teks di antara dua pola (misalnya isi array JSON).
     *
     * @param text       teks sumber
     * @param startRegex pola pembuka
     * @param endRegex   pola penutup
     * @return isi blok, atau string kosong jika tidak ditemukan
     */
    private String extractBlock(String text, String startRegex, String endRegex) {
        Matcher m = Pattern.compile(startRegex + "([\\s\\S]*?)" + endRegex).matcher(text);
        return m.find() ? m.group(1) : "";
    }

    public int getScreenWidth() {
        return mapWidth * tileWidth;
    }

    public int getScreenHeight() {
        return mapHeight * tileHeight;
    }
}
