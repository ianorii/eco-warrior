/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : PathfindingService.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Layanan pathfinding A* 8-arah pada grid TiledMap dengan validasi
             transisi region Connect dan okupansi antar-unit. Mendukung pencarian
             jalur langsung maupun jalur menuju jarak jangkauan target (range).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Sheep;
import model.TiledMap;
import model.Unit;
import model.UnitRole;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

public class PathfindingService {
    private static final int COST_STRAIGHT = 10;
    private static final int COST_DIAGONAL = 14;

    private static final int[][] DIRECTIONS = {
        { 0, -1, COST_STRAIGHT},
        { 0,  1, COST_STRAIGHT},
        {-1,  0, COST_STRAIGHT},
        { 1,  0, COST_STRAIGHT},
        {-1, -1, COST_DIAGONAL},
        { 1, -1, COST_DIAGONAL},
        {-1,  1, COST_DIAGONAL},
        { 1,  1, COST_DIAGONAL}
    };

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
            if (this.f != other.f) {
                return Integer.compare(this.f, other.f);
            }
            return Integer.compare(this.h, other.h);
        }
    }

    private TiledMap map;

    public PathfindingService(TiledMap map) {
        this.map = map;
    }

    public void setMap(TiledMap map) {
        this.map = map;
    }

    /**
     * Jarak Chebyshev dalam satuan tile antara dua koordinat.
     */
    public int chebyshevDistance(int c1, int r1, int c2, int r2) {
        return Math.max(Math.abs(c1 - c2), Math.abs(r1 - r2));
    }

    /**
     * Mengecek apakah dua tile berada di layer elevasi walkable yang sama
     * (atau salah satu berada di tangga penghubung REGION_CONNECT).
     */
    public boolean isSameLayer(int c1, int r1, int c2, int r2) {
        if (map == null || !map.hasWalkableLayer()) {
            return true;
        }
        int reg1 = map.getTileRegion(c1, r1);
        int reg2 = map.getTileRegion(c2, r2);
        if (reg1 == TiledMap.REGION_NONE || reg2 == TiledMap.REGION_NONE) {
            return false;
        }
        return reg1 == reg2 || reg1 == TiledMap.REGION_CONNECT || reg2 == TiledMap.REGION_CONNECT;
    }

    /**
     * Jarak piksel Euclidean antara tumpuan kaki kedua unit.
     */
    public double getFootDistancePx(Unit a, Unit b) {
        if (a == null || b == null) return Double.MAX_VALUE;
        return Math.hypot(a.getX() - b.getX(), a.getY() - b.getY());
    }

    /**
     * Mengecek apakah dua unit bersebelahan secara ortogonal (N/S/E/W) di layer yang sama.
     */
    public boolean isCardinalAdjacent(int c1, int r1, int c2, int r2) {
        return isSameLayer(c1, r1, c2, r2) && (Math.abs(c1 - c2) + Math.abs(r1 - r2) == 1);
    }

    /**
     * Mengecek apakah penyerang melee berada pada jarak tempur nyata (tile bersebelahan,
     * satu layer, serta jarak piksel kaki masuk dalam {@code maxReachPx}).
     */
    public boolean isWithinMeleeReach(Unit attacker, Unit target, int maxReachPx) {
        if (attacker == null || target == null || !attacker.isAlive() || !target.isAlive()) {
            return false;
        }
        int tw = getTileWidth();
        int th = getTileHeight();
        int ac = attacker.getTileCol(tw);
        int ar = attacker.getTileRow(th);
        int tc = target.getTileCol(tw);
        int tr = target.getTileRow(th);
        if (!isSameLayer(ac, ar, tc, tr) || chebyshevDistance(ac, ar, tc, tr) > 1) {
            return false;
        }
        return getFootDistancePx(attacker, target) <= maxReachPx;
    }

    /**
     * Mengecek apakah posisi (c1, r1) memenuhi jarak serang/heal {@code rangeTiles}
     * terhadap (c2, r2) DAN berada pada layer yang sama (tidak terhalang tebing beda elevasi).
     */
    public boolean isWithinActionRange(int c1, int r1, int c2, int r2, int rangeTiles) {
        if (c1 == c2 && r1 == r2) {
            return false;
        }
        if (!isSameLayer(c1, r1, c2, r2)) {
            return false;
        }
        int dc = Math.abs(c1 - c2);
        int dr = Math.abs(r1 - r2);
        if (rangeTiles <= 1) {
            return Math.max(dc, dr) <= rangeTiles;
        }
        // Untuk unit jarak jauh (Archer), gunakan radius Euclidean agar jarak diagonal tidak melampaui range
        return (dc * dc + dr * dr) <= (rangeTiles * rangeTiles);
    }

    /**
     * Mengecek apakah tile (col, row) ditempati unit hidup selain {@code self}.
     */
    public boolean isTileOccupiedByOther(int col, int row, Unit self, List<Unit> units) {
        if (units == null) return false;
        int tw = getTileWidth();
        int th = getTileHeight();
        for (Unit u : units) {
            if (u == null || u == self || !u.isAlive()) continue;
            if (u.getTileCol(tw) == col && u.getTileRow(th) == row) {
                return true;
            }
        }
        return false;
    }

    /**
     * Mengecek apakah tile (col, row) walkable dan bebas dari unit lain.
     */
    public boolean isTileWalkableFor(int col, int row, Unit self, List<Unit> units) {
        if (map == null || !map.isTileWalkable(col, row)) {
            return false;
        }
        return !isTileOccupiedByOther(col, row, self, units);
    }

    /**
     * Mencari jalur A* tepat menuju tile (goalCol, goalRow).
     */
    public List<int[]> findPath(Unit mover, int startCol, int startRow, int goalCol, int goalRow, List<Unit> units) {
        return searchPath(mover, startCol, startRow, goalCol, goalRow, 0, false, false, units);
    }

    /**
     * Mencari jalur A* terdekat menuju tile yang masuk jangkauan {@code rangeTiles}
     * dari target. Untuk Warrior melee, memprioritaskan tile ortogonal agar benar-benar rapat.
     */
    public List<int[]> findPathToRange(Unit mover, int startCol, int startRow,
                                       int targetCol, int targetRow, int rangeTiles, List<Unit> units) {
        int range = Math.max(1, rangeTiles);
        if (mover != null && mover.getRole() == UnitRole.WARRIOR && range <= 1) {
            if (!isCardinalAdjacent(startCol, startRow, targetCol, targetRow)) {
                List<int[]> cardinalPath = searchPath(mover, startCol, startRow, targetCol, targetRow, range, true, true, units);
                if (!cardinalPath.isEmpty()) {
                    return cardinalPath;
                }
            }
        }
        return searchPath(mover, startCol, startRow, targetCol, targetRow, range, true, false, units);
    }

    /**
     * Mengukur jarak langkah A* dari unit ke area jangkauan target (Integer.MAX_VALUE jika tidak terjangkau).
     */
    public int getPathDistanceToRange(Unit mover, int targetCol, int targetRow, int rangeTiles, List<Unit> units) {
        if (mover == null || map == null) return Integer.MAX_VALUE;
        int startCol = mover.getTileCol(getTileWidth());
        int startRow = mover.getTileRow(getTileHeight());
        if (isGoalReached(startCol, startRow, targetCol, targetRow, Math.max(1, rangeTiles), true, false)) {
            return 0;
        }
        List<int[]> path = findPathToRange(mover, startCol, startRow, targetCol, targetRow, rangeTiles, units);
        return path.isEmpty() ? Integer.MAX_VALUE : path.size();
    }

    /**
     * Mencari jalur A* agar domba (misal saat Burning) mendekat sampai jarak {@code rangeTiles}
     * dari target (misalnya Monk terdekat).
     */
    public List<int[]> findPathToRangeForSheep(Sheep sheep, int targetCol, int targetRow, int rangeTiles) {
        if (sheep == null || map == null) return Collections.emptyList();
        int cols = map.getMapWidth();
        int rows = map.getMapHeight();
        int startCol = sheep.getTileCol();
        int startRow = sheep.getTileRow();
        if (isOutOfBounds(startCol, startRow, cols, rows) || isOutOfBounds(targetCol, targetRow, cols, rows)) {
            return Collections.emptyList();
        }
        int range = Math.max(1, rangeTiles);
        if (isGoalReached(startCol, startRow, targetCol, targetRow, range, true, false)) {
            return Collections.emptyList();
        }
        return searchPathIgnoringUnits(null, startCol, startRow, targetCol, targetRow, range, true, false);
    }

    /**
     * Menggerakkan domba satu langkah sepanjang jalur A* aktifnya (misal saat Burning menuju Monk).
     */
    public void stepSheepAlongPath(Sheep sheep, int speedPx) {
        if (sheep == null || map == null) return;
        List<int[]> path = sheep.getPath();
        int idx = sheep.getWaypointIdx();
        if (path == null || idx >= path.size()) {
            sheep.setAnim(Sheep.Anim.IDLE);
            return;
        }

        int tw = getTileWidth();
        int th = getTileHeight();
        int[] wp = path.get(idx);
        int targetCol = wp[0];
        int targetRow = wp[1];

        int targetX = targetCol * tw + (tw / 2) - 32;
        int targetY = targetRow * th + (th / 2) - 32;
        int dx = targetX - sheep.getX();
        int dy = targetY - sheep.getY();

        if (dx == 0 && dy == 0) {
            sheep.setWaypointIdx(idx + 1);
            if (sheep.getWaypointIdx() >= path.size()) {
                sheep.setAnim(Sheep.Anim.IDLE);
            }
            return;
        }

        int stepX = clampStep(dx, speedPx);
        int stepY = clampStep(dy, speedPx);
        if (stepX < 0) sheep.setFacingLeft(true);
        else if (stepX > 0) sheep.setFacingLeft(false);

        sheep.setX(sheep.getX() + stepX);
        sheep.setY(sheep.getY() + stepY);
        sheep.syncTileFromPixels(tw, th);
        sheep.setActiveRegion(map.getTileRegion(sheep.getTileCol(), sheep.getTileRow()));
        sheep.setAnim(Sheep.Anim.MOVE);

        if (sheep.getFireEffect() != null) {
            sheep.getFireEffect().setX(sheep.getX() + 12);
            sheep.getFireEffect().setY(sheep.getY() + 2);
        }

        if (sheep.getX() == targetX && sheep.getY() == targetY) {
            sheep.setWaypointIdx(idx + 1);
        }
    }

    private List<int[]> searchPath(Unit mover, int startCol, int startRow,
                                   int targetCol, int targetRow, int rangeTiles,
                                   boolean excludeExactTargetTile, boolean cardinalOnly, List<Unit> units) {
        if (map == null) return Collections.emptyList();
        int cols = map.getMapWidth();
        int rows = map.getMapHeight();
        if (cols <= 0 || rows <= 0) return Collections.emptyList();
        if (isOutOfBounds(startCol, startRow, cols, rows) || isOutOfBounds(targetCol, targetRow, cols, rows)) {
            return Collections.emptyList();
        }
        if (isGoalReached(startCol, startRow, targetCol, targetRow, rangeTiles, excludeExactTargetTile, cardinalOnly)) {
            return Collections.emptyList();
        }
        if (rangeTiles == 0 && !isTileWalkableFor(targetCol, targetRow, mover, units)) {
            return Collections.emptyList();
        }

        int[][] bestG = new int[rows][cols];
        for (int[] rowArr : bestG) {
            Arrays.fill(rowArr, Integer.MAX_VALUE);
        }
        boolean[][] closed = new boolean[rows][cols];

        PriorityQueue<Node> openSet = new PriorityQueue<>();
        bestG[startRow][startCol] = 0;
        openSet.add(new Node(startCol, startRow, 0, heuristic(startCol, startRow, targetCol, targetRow), null));

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            if (closed[current.row][current.col]) continue;

            if (isGoalReached(current.col, current.row, targetCol, targetRow, rangeTiles, excludeExactTargetTile, cardinalOnly)) {
                return reconstructPath(current);
            }
            closed[current.row][current.col] = true;

            int currentRegion = map.getTileRegion(current.col, current.row);
            for (int[] dir : DIRECTIONS) {
                int dc = dir[0];
                int dr = dir[1];
                int stepCost = dir[2];
                int nextCol = current.col + dc;
                int nextRow = current.row + dr;

                if (isOutOfBounds(nextCol, nextRow, cols, rows) || closed[nextRow][nextCol]) {
                    continue;
                }

                int nextRegion = map.getTileRegion(nextCol, nextRow);
                if (!isTileWalkableFor(nextCol, nextRow, mover, units)
                        || !isRegionTransitionAllowed(currentRegion, nextRegion)) {
                    continue;
                }

                if (dc != 0 && dr != 0) {
                    int adjColReg = map.getTileRegion(current.col + dc, current.row);
                    int adjRowReg = map.getTileRegion(current.col, current.row + dr);
                    if (!isTileWalkableFor(current.col + dc, current.row, mover, units)
                            || !isTileWalkableFor(current.col, current.row + dr, mover, units)
                            || !isRegionTransitionAllowed(currentRegion, adjColReg)
                            || !isRegionTransitionAllowed(currentRegion, adjRowReg)) {
                        continue;
                    }
                }

                int tentativeG = current.g + stepCost;
                if (tentativeG < bestG[nextRow][nextCol]) {
                    bestG[nextRow][nextCol] = tentativeG;
                    int h = heuristic(nextCol, nextRow, targetCol, targetRow);
                    openSet.add(new Node(nextCol, nextRow, tentativeG, h, current));
                }
            }
        }

        if (!unitsEmpty(units)) {
            return searchPathIgnoringUnits(mover, startCol, startRow, targetCol, targetRow, rangeTiles, excludeExactTargetTile, cardinalOnly);
        }
        return Collections.emptyList();
    }

    private List<int[]> searchPathIgnoringUnits(Unit mover, int startCol, int startRow,
                                                int targetCol, int targetRow, int rangeTiles,
                                                boolean excludeExactTargetTile, boolean cardinalOnly) {
        int cols = map.getMapWidth();
        int rows = map.getMapHeight();
        int[][] bestG = new int[rows][cols];
        for (int[] rowArr : bestG) {
            Arrays.fill(rowArr, Integer.MAX_VALUE);
        }
        boolean[][] closed = new boolean[rows][cols];
        PriorityQueue<Node> openSet = new PriorityQueue<>();
        bestG[startRow][startCol] = 0;
        openSet.add(new Node(startCol, startRow, 0, heuristic(startCol, startRow, targetCol, targetRow), null));

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            if (closed[current.row][current.col]) continue;
            if (isGoalReached(current.col, current.row, targetCol, targetRow, rangeTiles, excludeExactTargetTile, cardinalOnly)) {
                return reconstructPath(current);
            }
            closed[current.row][current.col] = true;
            int currentRegion = map.getTileRegion(current.col, current.row);
            for (int[] dir : DIRECTIONS) {
                int nextCol = current.col + dir[0];
                int nextRow = current.row + dir[1];
                if (isOutOfBounds(nextCol, nextRow, cols, rows) || closed[nextRow][nextCol]) continue;
                int nextRegion = map.getTileRegion(nextCol, nextRow);
                if (!map.isTileWalkable(nextCol, nextRow) || !isRegionTransitionAllowed(currentRegion, nextRegion)) {
                    continue;
                }
                if (dir[0] != 0 && dir[1] != 0) {
                    if (!map.isTileWalkable(current.col + dir[0], current.row)
                            || !map.isTileWalkable(current.col, current.row + dir[1])) {
                        continue;
                    }
                }
                int tentativeG = current.g + dir[2];
                if (tentativeG < bestG[nextRow][nextCol]) {
                    bestG[nextRow][nextCol] = tentativeG;
                    openSet.add(new Node(nextCol, nextRow, tentativeG, heuristic(nextCol, nextRow, targetCol, targetRow), current));
                }
            }
        }
        return Collections.emptyList();
    }

    private boolean unitsEmpty(List<Unit> units) {
        return units == null || units.isEmpty();
    }

    private boolean isGoalReached(int col, int row, int targetCol, int targetRow,
                                  int rangeTiles, boolean excludeExactTargetTile, boolean cardinalOnly) {
        if (rangeTiles <= 0) {
            return col == targetCol && row == targetRow;
        }
        if (cardinalOnly) {
            return isCardinalAdjacent(col, row, targetCol, targetRow);
        }
        if (excludeExactTargetTile) {
            return isWithinActionRange(col, row, targetCol, targetRow, rangeTiles);
        }
        return chebyshevDistance(col, row, targetCol, targetRow) <= rangeTiles && isSameLayer(col, row, targetCol, targetRow);
    }

    /**
     * Merapatkan posisi piksel penyerang melee ke arah target saat sudah berada di tile bersebelahan
     * namun jarak pikselnya masih di luar jangkauan pukul.
     */
    public boolean stepCloserToUnitPixels(Unit mover, Unit target, int speedPx, List<Unit> units) {
        if (mover == null || target == null || map == null) return false;
        int diffX = target.getX() - mover.getX();
        int diffY = target.getY() - mover.getY();
        int dx = clampStep(diffX, speedPx);
        int dy = clampStep(diffY, speedPx);
        if (dx == 0 && dy == 0) return false;

        if (dx < 0) mover.setFacingLeft(true);
        else if (dx > 0) mover.setFacingLeft(false);

        int tw = getTileWidth();
        int th = getTileHeight();
        int targetCol = target.getTileCol(tw);
        int targetRow = target.getTileRow(th);

        int activeRegion = mover.getActiveRegion();
        if (activeRegion == TiledMap.REGION_NONE && map.hasWalkableLayer()) {
            activeRegion = map.getPixelRegion(mover.getX() + 48, mover.getY() + 63);
        }

        int curX = mover.getX();
        int curY = mover.getY();
        int maxW = Math.max(0, map.getScreenWidth() - 96);
        int maxH = Math.max(0, map.getScreenHeight() - 96);

        int stepX = Integer.signum(dx);
        for (int i = 0; i < Math.abs(dx); i++) {
            int nextX = curX + stepX;
            int nc = Math.floorDiv(nextX + 48, tw);
            int nr = Math.floorDiv(curY + 63, th);
            if (nextX >= 0 && nextX <= maxW && !(nc == targetCol && nr == targetRow)
                    && !isTileOccupiedByOther(nc, nr, mover, units)
                    && map.isCharacterMoveAllowed(nextX, curY, activeRegion)) {
                curX = nextX;
                activeRegion = map.resolveActiveRegion(curX, curY, activeRegion);
            } else {
                break;
            }
        }

        int stepY = Integer.signum(dy);
        for (int i = 0; i < Math.abs(dy); i++) {
            int nextY = curY + stepY;
            int nc = Math.floorDiv(curX + 48, tw);
            int nr = Math.floorDiv(nextY + 63, th);
            if (nextY >= 0 && nextY <= maxH && !(nc == targetCol && nr == targetRow)
                    && !isTileOccupiedByOther(nc, nr, mover, units)
                    && map.isCharacterMoveAllowed(curX, nextY, activeRegion)) {
                curY = nextY;
                activeRegion = map.resolveActiveRegion(curX, curY, activeRegion);
            } else {
                break;
            }
        }

        boolean moved = (curX != mover.getX() || curY != mover.getY());
        mover.setX(curX);
        mover.setY(curY);
        mover.setActiveRegion(activeRegion);
        mover.setAction(moved ? "RUN" : "IDLE");
        return moved;
    }

    /**
     * Menggerakkan unit sepanjang waypoint A* aktif sambil memeriksa kolisi antar-unit & peta.
     */
    public void stepAlongPath(Unit unit, int speedPx, List<Unit> units) {
        if (unit == null || map == null) return;
        List<int[]> path = unit.getPath();
        int idx = unit.getWaypointIdx();
        if (path == null || idx >= path.size()) {
            unit.setAction("IDLE");
            return;
        }

        int tw = getTileWidth();
        int th = getTileHeight();
        int[] wp = path.get(idx);
        int targetCol = wp[0];
        int targetRow = wp[1];

        int curCol = unit.getTileCol(tw);
        int curRow = unit.getTileRow(th);

        // Jika tile waypoint berikutnya ditempati unit lain saat hendak masuk, tahan sebentar atau hitung ulang rute
        if (!(targetCol == curCol && targetRow == curRow)
                && isTileOccupiedByOther(targetCol, targetRow, unit, units)) {
            unit.setStuckTicks(unit.getStuckTicks() + 1);
            if (unit.getStuckTicks() >= 2 && unit.getGoalCol() >= 0 && unit.getGoalRow() >= 0) {
                unit.clearNavigation();
            }
            unit.setAction("IDLE");
            return;
        }
        unit.setStuckTicks(0);

        int targetX = targetCol * tw + (tw / 2) - 48;
        int targetY = targetRow * th + (th / 2) - 63;
        int diffX = targetX - unit.getX();
        int diffY = targetY - unit.getY();

        if (diffX == 0 && diffY == 0) {
            unit.setWaypointIdx(idx + 1);
            if (unit.getWaypointIdx() >= path.size()) {
                unit.setAction("IDLE");
            }
            return;
        }

        int dx = clampStep(diffX, speedPx);
        int dy = clampStep(diffY, speedPx);

        boolean isCardinalMove = (targetCol == curCol) || (targetRow == curRow);
        if (isCardinalMove) {
            if (targetCol != curCol && diffY != 0) {
                dx = 0;
            } else if (targetRow != curRow && diffX != 0) {
                dy = 0;
            }
        }

        if (dx < 0) unit.setFacingLeft(true);
        else if (dx > 0) unit.setFacingLeft(false);

        int activeRegion = unit.getActiveRegion();
        if (activeRegion == TiledMap.REGION_NONE && map.hasWalkableLayer()) {
            activeRegion = map.getPixelRegion(unit.getX() + 48, unit.getY() + 63);
        }

        int curX = unit.getX();
        int curY = unit.getY();
        int maxW = Math.max(0, map.getScreenWidth() - 96);
        int maxH = Math.max(0, map.getScreenHeight() - 96);

        int stepX = Integer.signum(dx);
        for (int i = 0; i < Math.abs(dx); i++) {
            int nextX = curX + stepX;
            if (nextX >= 0 && nextX <= maxW && map.isCharacterMoveAllowed(nextX, curY, activeRegion)) {
                curX = nextX;
                activeRegion = map.resolveActiveRegion(curX, curY, activeRegion);
            } else {
                break;
            }
        }

        int stepY = Integer.signum(dy);
        for (int i = 0; i < Math.abs(dy); i++) {
            int nextY = curY + stepY;
            if (nextY >= 0 && nextY <= maxH && map.isCharacterMoveAllowed(curX, nextY, activeRegion)) {
                curY = nextY;
                activeRegion = map.resolveActiveRegion(curX, curY, activeRegion);
            } else {
                break;
            }
        }

        unit.setX(curX);
        unit.setY(curY);
        unit.setActiveRegion(activeRegion);
        unit.setAction("RUN");

        if (curX == targetX && curY == targetY) {
            unit.setWaypointIdx(idx + 1);
        }
    }

    private boolean isOutOfBounds(int col, int row, int cols, int rows) {
        return col < 0 || row < 0 || col >= cols || row >= rows;
    }

    private int heuristic(int col, int row, int goalCol, int goalRow) {
        int dx = Math.abs(goalCol - col);
        int dy = Math.abs(goalRow - row);
        int min = Math.min(dx, dy);
        int max = Math.max(dx, dy);
        return COST_DIAGONAL * min + COST_STRAIGHT * (max - min);
    }

    private boolean isRegionTransitionAllowed(int fromRegion, int toRegion) {
        if (!map.hasWalkableLayer()) return true;
        if (fromRegion == TiledMap.REGION_NONE || toRegion == TiledMap.REGION_NONE) return false;
        return fromRegion == toRegion || fromRegion == TiledMap.REGION_CONNECT || toRegion == TiledMap.REGION_CONNECT;
    }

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

    private int clampStep(int diff, int maxStep) {
        if (diff == 0) return 0;
        int mag = Math.min(Math.abs(diff), maxStep);
        return (diff > 0) ? mag : -mag;
    }

    private int getTileWidth() {
        return (map != null && map.getTileWidth() > 0) ? map.getTileWidth() : 32;
    }

    private int getTileHeight() {
        return (map != null && map.getTileHeight() > 0) ? map.getTileHeight() : 32;
    }
}
