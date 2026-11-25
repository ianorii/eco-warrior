/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Pathfinder.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Modul presenter untuk algoritma pathfinding A* (A-Star) 8 arah
             (mendukung gerak lurus dan diagonal) berdasarkan data walkable
             peta TiledMap, aturan transisi Connect, dan okupansi tile dinamis.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
import model.TiledMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

public class Pathfinder {
    private static final int COST_STRAIGHT = 10; // Biaya langkah lurus (atas/bawah/kiri/kanan)
    private static final int COST_DIAGONAL = 14; // Biaya langkah diagonal (~10 * akar(2))

    // 8 arah pergerakan yang diizinkan: {deltaCol, deltaRow, biaya}
    private static final int[][] DIRECTIONS = {
        { 0, -1, COST_STRAIGHT}, // Atas
        { 0,  1, COST_STRAIGHT}, // Bawah
        {-1,  0, COST_STRAIGHT}, // Kiri
        { 1,  0, COST_STRAIGHT}, // Kanan
        {-1, -1, COST_DIAGONAL}, // Kiri-Atas (diagonal)
        { 1, -1, COST_DIAGONAL}, // Kanan-Atas (diagonal)
        {-1,  1, COST_DIAGONAL}, // Kiri-Bawah (diagonal)
        { 1,  1, COST_DIAGONAL}  // Kanan-Bawah (diagonal)
    };

    /**
     * Simpul grid A* yang menyimpan koordinat tile, biaya tempuh g,
     * estimasi jarak sisa h (heuristik), total skor f = g + h, dan parent untuk rekonstruksi jalur.
     */
    private static final class Node implements Comparable<Node> {
        final int col;
        final int row;
        final int g;
        final int h;
        final int f;
        final Node parent;

        Node(int col, int row, int g, int h, Node parent) {
            this.col = col;
            this.row = row;
            this.g = g;
            this.h = h;
            this.f = g + h;
            this.parent = parent;
        }

        @Override
        public int compareTo(Node other) {
            // Prioritaskan nilai f terkecil; jika seri, pilih heuristik h terkecil
            if (this.f != other.f) {
                return Integer.compare(this.f, other.f);
            }
            return Integer.compare(this.h, other.h);
        }
    }

    private TiledMap model;                   // Referensi peta beserta grid walkable & region
    private CollisionManager collisionManager; // Referensi validasi okupansi tile karakter lain

    /**
     * Constructor : menyiapkan Pathfinder dengan peta dan pengelola kolisi.
     *
     * @param model            model peta TiledMap
     * @param collisionManager pengelola okupansi tile dinamis
     */
    public Pathfinder(TiledMap model, CollisionManager collisionManager) {
        this.model = model;
        this.collisionManager = collisionManager;
    }

    // Setter referensi peta
    public void setModel(TiledMap model) {
        this.model = model;
    }

    // Setter referensi collision manager
    public void setCollisionManager(CollisionManager collisionManager) {
        this.collisionManager = collisionManager;
    }

    /**
     * Mencari jalur terpendek menggunakan algoritma A* (8 arah dengan jarak Octile)
     * dari tile awal ke tile tujuan untuk karakter {@code mover}.
     *
     * @param mover    karakter yang akan mencari jalur (dikecualikan dari self-occupancy)
     * @param startCol kolom tile awal
     * @param startRow baris tile awal
     * @param goalCol  kolom tile tujuan
     * @param goalRow  baris tile tujuan
     * @return daftar tile {col, row} berurutan dari langkah pertama ke tujuan, atau list kosong jika tidak ada jalur
     */
    public List<int[]> findPath(Character mover, int startCol, int startRow, int goalCol, int goalRow) {
        if (model == null) {
            return Collections.emptyList();
        }

        int cols = model.getMapWidth();
        int rows = model.getMapHeight();
        if (cols <= 0 || rows <= 0) {
            return Collections.emptyList();
        }

        // Pastikan titik awal dan tujuan berada di dalam batas grid peta
        if (startCol < 0 || nextOutOfBounds(startCol, startRow, cols, rows) ||
            nextOutOfBounds(goalCol, goalRow, cols, rows)) {
            return Collections.emptyList();
        }

        // Sudah berada di tile tujuan
        if (startCol == goalCol && startRow == goalRow) {
            return Collections.emptyList();
        }

        // Abaikan pencarian jika tile tujuan tidak walkable atau ditempati karakter lain
        if (!isTileValidFor(goalCol, goalRow, mover)) {
            return Collections.emptyList();
        }

        // Matriks biaya g terbaik sejauh ini dan penanda tile yang sudah selesai dievaluasi
        int[][] bestG = new int[rows][cols];
        for (int[] rowArr : bestG) {
            Arrays.fill(rowArr, Integer.MAX_VALUE);
        }
        boolean[][] closed = new boolean[rows][cols];

        PriorityQueue<Node> openSet = new PriorityQueue<>();
        int startH = heuristic(startCol, startRow, goalCol, goalRow);
        bestG[startRow][startCol] = 0;
        openSet.add(new Node(startCol, startRow, 0, startH, null));

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            if (closed[current.row][current.col]) {
                continue;
            }
            // Tujuan tercapai: bangun ulang urutan tile dari awal ke tujuan
            if (current.col == goalCol && current.row == goalRow) {
                return reconstructPath(current);
            }
            closed[current.row][current.col] = true;

            int currentRegion = model.getTileRegion(current.col, current.row);

            for (int[] dir : DIRECTIONS) {
                int dc = dir[0];
                int dr = dir[1];
                int stepCost = dir[2];
                int nextCol = current.col + dc;
                int nextRow = current.row + dr;

                if (nextOutOfBounds(nextCol, nextRow, cols, rows) || closed[nextRow][nextCol]) {
                    continue;
                }

                int nextRegion = model.getTileRegion(nextCol, nextRow);
                // Tile tujuan harus walkable dan mematuhi aturan transisi antar-region
                if (!isTileValidFor(nextCol, nextRow, mover) ||
                    !isRegionTransitionAllowed(currentRegion, nextRegion)) {
                    continue;
                }

                // Untuk gerak diagonal, kedua tetangga lurusnya harus valid agar karakter
                // tidak memotong sudut air/karakter atau melompati tangga Connect
                if (dc != 0 && dr != 0) {
                    int adjColRegion = model.getTileRegion(current.col + dc, current.row);
                    int adjRowRegion = model.getTileRegion(current.col, current.row + dr);
                    if (!isTileValidFor(current.col + dc, current.row, mover) ||
                        !isTileValidFor(current.col, current.row + dr, mover) ||
                        !isRegionTransitionAllowed(currentRegion, adjColRegion) ||
                        !isRegionTransitionAllowed(currentRegion, adjRowRegion)) {
                        continue;
                    }
                }

                int tentativeG = current.g + stepCost;
                if (tentativeG < bestG[nextRow][nextCol]) {
                    bestG[nextRow][nextCol] = tentativeG;
                    int h = heuristic(nextCol, nextRow, goalCol, goalRow);
                    openSet.add(new Node(nextCol, nextRow, tentativeG, h, current));
                }
            }
        }

        // Tidak ada jalur yang menghubungkan titik awal dan tujuan
        return Collections.emptyList();
    }

    private boolean nextOutOfBounds(int col, int row, int cols, int rows) {
        return col < 0 || row < 0 || col >= cols || row >= rows;
    }

    /**
     * Menghitung jarak heuristik Octile (optimal dan konsisten untuk grid 8 arah).
     */
    private int heuristic(int col, int row, int goalCol, int goalRow) {
        int dx = Math.abs(goalCol - col);
        int dy = Math.abs(goalRow - row);
        int min = Math.min(dx, dy);
        int max = Math.max(dx, dy);
        return COST_DIAGONAL * min + COST_STRAIGHT * (max - min);
    }

    /**
     * Memeriksa apakah tile dapat dilalui (walkable pada peta dan tidak ditempati karakter lain).
     */
    private boolean isTileValidFor(int col, int row, Character mover) {
        if (collisionManager != null) {
            return collisionManager.isTileWalkableFor(col, row, mover);
        }
        return model.isTileWalkable(col, row);
    }

    /**
     * Memeriksa apakah transisi antar-region diperbolehkan:
     * harus berada di region yang sama, atau masuk/keluar melalui tile Connect.
     */
    private boolean isRegionTransitionAllowed(int fromRegion, int toRegion) {
        if (!model.hasWalkableLayer()) {
            return true;
        }
        if (fromRegion == TiledMap.REGION_NONE || toRegion == TiledMap.REGION_NONE) {
            return false;
        }
        return fromRegion == toRegion ||
               fromRegion == TiledMap.REGION_CONNECT ||
               toRegion == TiledMap.REGION_CONNECT;
    }

    /**
     * Menyusun ulang daftar waypoint dari simpul tujuan kembali ke awal, lalu membalik urutannya.
     */
    private List<int[]> reconstructPath(Node goalNode) {
        List<int[]> path = new ArrayList<>();
        Node curr = goalNode;
        while (curr != null && curr.parent != null) {
            path.add(new int[]{curr.col, curr.row});
            curr = curr.parent;
        }
        Collections.reverse(path);
        return path;
    }
}
