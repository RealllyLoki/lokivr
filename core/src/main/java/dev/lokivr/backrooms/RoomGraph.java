package dev.lokivr.backrooms;

import dev.lokivr.util.Noise;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Seeded Backrooms layout generator: a grid maze with rooms, dead ends and one
 * exit stair. Pure data - the MC side turns cells into blocks.
 *
 * Cell values: 0 = wall, 1 = corridor, 2 = room floor, 3 = exit stair.
 */
public final class RoomGraph {

    public static final int WALL = 0, CORRIDOR = 1, ROOM = 2, EXIT = 3;

    public final int width;
    public final int height;
    public final int[] cells;
    public final int spawnX, spawnZ;
    public final int exitX, exitZ;
    public final List<int[]> roomCenters;

    private RoomGraph(int w, int h, int[] cells, int sx, int sz, int ex, int ez, List<int[]> rooms) {
        this.width = w; this.height = h; this.cells = cells;
        this.spawnX = sx; this.spawnZ = sz; this.exitX = ex; this.exitZ = ez;
        this.roomCenters = rooms;
    }

    public int at(int x, int z) {
        if (x < 0 || z < 0 || x >= width || z >= height) return WALL;
        return cells[z * width + x];
    }

    public boolean walkable(int x, int z) { return at(x, z) != WALL; }

    /** Random walkable cell that is at least `minDistance` from the spawn (chaser start). */
    public int[] farCell(Noise.Lcg rnd, int minDistance) {
        for (int attempt = 0; attempt < 512; attempt++) {
            int x = rnd.nextInt(width), z = rnd.nextInt(height);
            if (!walkable(x, z)) continue;
            double d = Math.hypot(x - spawnX, z - spawnZ);
            if (d >= minDistance) return new int[]{x, z};
        }
        return new int[]{exitX, exitZ};
    }

    /** Breadth-first path from -> to, as cell coordinates. Used by the chaser AI. */
    public List<int[]> path(int fromX, int fromZ, int toX, int toZ) {
        List<int[]> out = new ArrayList<>();
        if (!walkable(fromX, fromZ) || !walkable(toX, toZ)) return out;

        int n = width * height;
        int[] prev = new int[n];
        java.util.Arrays.fill(prev, -1);
        boolean[] seen = new boolean[n];
        Deque<Integer> q = new ArrayDeque<>();
        int start = fromZ * width + fromX, goal = toZ * width + toX;
        seen[start] = true;
        q.add(start);

        int[] dx = {1, -1, 0, 0}, dz = {0, 0, 1, -1};
        while (!q.isEmpty()) {
            int cur = q.poll();
            if (cur == goal) break;
            int cx = cur % width, cz = cur / width;
            for (int i = 0; i < 4; i++) {
                int nx = cx + dx[i], nz = cz + dz[i];
                if (nx < 0 || nz < 0 || nx >= width || nz >= height) continue;
                int idx = nz * width + nx;
                if (seen[idx] || !walkable(nx, nz)) continue;
                seen[idx] = true;
                prev[idx] = cur;
                q.add(idx);
            }
        }
        if (!seen[goal]) return out;

        for (int c = goal; c != -1; c = prev[c]) out.add(0, new int[]{c % width, c / width});
        return out;
    }

    // ------------------------------------------------------------ generation
    public static RoomGraph generate(long seed, int width, int height,
                                     int corridorWidth, int roomMin, int roomMax, int loopChance) {
        Noise.Lcg rnd = new Noise.Lcg(seed);
        int[] cells = new int[width * height];       // all WALL

        int spawnX = width / 2, spawnZ = height / 2;
        carveCross(cells, width, height, spawnX, spawnZ, corridorWidth);

        // rooms sprinkled on the grid
        List<int[]> rooms = new ArrayList<>();
        int roomCount = Math.max(4, (width * height) / 240);
        for (int i = 0; i < roomCount; i++) {
            int rw = roomMin + rnd.nextInt(Math.max(1, roomMax - roomMin + 1));
            int rh = roomMin + rnd.nextInt(Math.max(1, roomMax - roomMin + 1));
            int rx = 2 + rnd.nextInt(Math.max(1, width - rw - 4));
            int rz = 2 + rnd.nextInt(Math.max(1, height - rh - 4));
            for (int z = rz; z < rz + rh; z++)
                for (int x = rx; x < rx + rw; x++)
                    cells[z * width + x] = ROOM;
            rooms.add(new int[]{rx + rw / 2, rz + rh / 2});

            // corridor from the room to the nearest main cross
            carveLine(cells, width, height, rx + rw / 2, rz + rh / 2, spawnX, rz + rh / 2, corridorWidth);
            carveLine(cells, width, height, spawnX, rz + rh / 2, spawnX, spawnZ, corridorWidth);
        }

        // loops so it is not a perfect tree (backrooms corridors loop)
        for (int i = 0; i < width * height / 90; i++) {
            if (!rnd.chance(loopChance)) continue;
            int x = 1 + rnd.nextInt(width - 2), z = 1 + rnd.nextInt(height - 2);
            if (cells[z * width + x] != WALL) continue;
            cells[z * width + x] = CORRIDOR;
        }

        // exit: farthest walkable cell from spawn, marked EXIT
        int ex = spawnX, ez = spawnZ;
        double best = -1;
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                if (cells[z * width + x] == WALL) continue;
                double d = Math.hypot(x - spawnX, z - spawnZ);
                if (d > best) { best = d; ex = x; ez = z; }
            }
        }
        cells[ez * width + ex] = EXIT;

        return new RoomGraph(width, height, cells, spawnX, spawnZ, ex, ez, rooms);
    }

    private static void carveCross(int[] cells, int w, int h, int cx, int cz, int t) {
        int half = t / 2;
        for (int x = 1; x < w - 1; x++)
            for (int k = -half; k <= half; k++) set(cells, w, h, x, cz + k, CORRIDOR);
        for (int z = 1; z < h - 1; z++)
            for (int k = -half; k <= half; k++) set(cells, w, h, cx + k, z, CORRIDOR);
    }

    private static void carveLine(int[] cells, int w, int h, int x0, int z0, int x1, int z1, int t) {
        int half = Math.max(0, t / 2);
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int i = 0; i <= steps; i++) {
            double f = steps == 0 ? 0 : (double) i / steps;
            int x = (int) Math.round(x0 + (x1 - x0) * f);
            int z = (int) Math.round(z0 + (z1 - z0) * f);
            for (int a = -half; a <= half; a++)
                for (int b = -half; b <= half; b++)
                    set(cells, w, h, x + a, z + b, CORRIDOR);
        }
    }

    private static void set(int[] cells, int w, int h, int x, int z, int v) {
        if (x <= 0 || z <= 0 || x >= w - 1 || z >= h - 1) return;
        cells[z * w + x] = v;
    }
}
