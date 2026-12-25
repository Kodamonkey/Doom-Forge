package dev.doomforge.murk.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.doomforge.murk.MurkView;
import dev.doomforge.murk.core.Mist;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Turns the fog around a place into two meshes. The sheets are what one sees from above: its ceiling, with a
 * few more under it. The puffs are its sides: soft balls that always face the camera, along the edge and a few on the ceiling.
 */
final class BankShape {
    static final int CELL = 8;
    private static final int SHEETS = 4;
    /** Blocks between one sheet and the next. */
    private static final float SHEETS_APART = 4;
    /** The highest one hangs this much below the end of the fog. */
    private static final float UNDER_CEILING = 3.5F;
    /** Blocks above the ground over which a sheet appears, so that it does not cut the land with a line. */
    private static final float OFF_GROUND = 3;
    private static final float SHEET_STRENGTH = 0.46F;
    /** Blocks the texture of a sheet covers. */
    private static final int PATCH = 64;
    private static final float PUFFS_APART = 5.5F;
    private static final float PUFF_STRENGTH = 0.6F;
    private static final float CROWN_STRENGTH = 0.4F;
    private static final float SMALLEST_PUFF = 6.5F;
    private static final float LARGEST_PUFF = 11;
    /** What the colour of a vertex can say, at most. The shader has the same two. */
    private static final float PUFF_SCALE = 16;
    private static final float HEIGHT_SCALE = 32;

    private final int originX;
    private final int originZ;
    private final int reach;
    private final int side;
    private final Mist mist;
    private final MurkView view;
    private final float[] cover;
    private final float[] top;
    private final float[] ground;

    BankShape(ClientLevel level, MurkView view, int originX, int originZ, int reach) {
        this.originX = originX;
        this.originZ = originZ;
        this.reach = reach;
        this.view = view;
        mist = view.mist();
        side = reach * 2 + 1;
        cover = new float[side * side];
        top = new float[side * side];
        ground = new float[side * side];
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                int x = originX + local(i);
                int z = originZ + local(j);
                int at = i * side + j;
                double c = mist.cover(x, z);
                top[at] = (float) mist.ceiling(x, z, c);
                if (c > 0 && level.hasChunk(x >> 4, z >> 4)) {
                    cover[at] = (float) c;
                    ground[at] = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                }
            }
        }
    }

    private int local(int index) {
        return (index - reach) * CELL;
    }

    private float left(int i, int j, float y) {
        return (float) view.clearings().left(originX + local(i), y, originZ + local(j));
    }

    boolean isEmpty() {
        for (float c : cover) {
            if (c > 0) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    MeshData sheets() {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] strength = new float[side * side];
        for (int sheet = SHEETS - 1; sheet >= 0; sheet--) {
            float under = UNDER_CEILING + sheet * SHEETS_APART;
            Arrays.fill(strength, 0);
            for (int i = 0; i < side; i++) {
                for (int j = 0; j < side; j++) {
                    int at = i * side + j;
                    float y = top[at] - under;
                    if (cover[at] > 0 && y > ground[at] && y > mist.floor()) {
                        // The edge belongs to the puffs.
                        strength[at] = SHEET_STRENGTH * ramp(0.35F, 1, cover[at] * left(i, j, y))
                                * Math.min(1, (y - ground[at]) / OFF_GROUND);
                    }
                }
            }
            for (int i = 0; i < side - 1; i++) {
                for (int j = 0; j < side - 1; j++) {
                    int a = i * side + j;
                    if (strength[a] + strength[a + 1] + strength[a + side] + strength[a + side + 1] > 0) {
                        sheetCorner(out, i, j, under, sheet, strength);
                        sheetCorner(out, i, j + 1, under, sheet, strength);
                        sheetCorner(out, i + 1, j + 1, under, sheet, strength);
                        sheetCorner(out, i + 1, j, under, sheet, strength);
                    }
                }
            }
        }
        return out.build();
    }

    private void sheetCorner(BufferBuilder out, int i, int j, float under, int sheet, float[] strength) {
        int at = i * side + j;
        // Each sheet with its own piece of the texture: the same holes one over another would show.
        float shift = sheet * 0.37F;
        float shade = 1 - 0.05F * sheet;
        out.addVertex(local(i), top[at] - under, local(j))
                .setUv((Math.floorMod(originX, PATCH) + local(i)) / (float) PATCH + shift,
                        (Math.floorMod(originZ, PATCH) + local(j)) / (float) PATCH + shift * 1.7F)
                .setColor(shade, slope(at, i, side), slope(at, j, 1), strength[at]);
    }

    /** How much the ceiling climbs there, from 2 down for each block to 2 up, as 0 to 1. */
    private float slope(int at, int index, int step) {
        int before = index == 0 ? at : at - step;
        int after = index == side - 1 ? at : at + step;
        return Mth.clamp((top[after] - top[before]) / (2 * CELL) / 4 + 0.5F, 0, 1);
    }

    /** Each corner is at the middle of its puff; the shader opens them towards the camera. */
    @Nullable
    MeshData puffs() {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                int at = i * side + j;
                if (cover[at] == 0) {
                    continue;
                }
                float from = Math.max(ground[at], (float) mist.floor()) + 2;
                float to = top[at] - 3;
                int level = 0;
                for (float y = from; y <= to; y += PUFFS_APART) {
                    float thick = cover[at] * left(i, j, y);
                    // As in a real bank, the outermost are the faintest; deep inside nobody would see them.
                    float strength = PUFF_STRENGTH * ramp(0.03F, 0.6F, thick) * (1 - ramp(0.97F, 1, thick));
                    if (strength > 0.02F) {
                        puff(out, i, j, y, y - ground[at], strength, scramble(originX + local(i), originZ + local(j), level));
                    }
                    level++;
                }
                // A few over the middle, so that its ceiling is not the clean line of a sheet.
                float crown = top[at] - 4;
                if ((i + j) % 2 == 0 && cover[at] > 0.6F && crown > from) {
                    float strength = CROWN_STRENGTH * left(i, j, crown);
                    if (strength > 0.02F) {
                        puff(out, i, j, crown, crown - ground[at], strength,
                                scramble(originX + local(i), originZ + local(j), -1));
                    }
                }
            }
        }
        return out.build();
    }

    private void puff(BufferBuilder out, int i, int j, float y, float height, float strength, int chance) {
        float x = local(i) + (unit(chance) - 0.5F) * CELL;
        float z = local(j) + (unit(chance >> 8) - 0.5F) * CELL;
        float up = (unit(chance >> 16) - 0.5F) * 3;
        float size = Mth.lerp(unit(chance >> 12), SMALLEST_PUFF, LARGEST_PUFF) / PUFF_SCALE;
        float above = Mth.clamp((height + up) / HEIGHT_SCALE, 0, 1);
        for (int corner = 0; corner < 4; corner++) {
            out.addVertex(x, y + up, z).setUv(corner == 1 || corner == 2 ? 1 : -1, corner >= 2 ? 1 : -1)
                    .setColor(size, unit(chance >> 4), above, strength);
        }
    }

    private static float ramp(float from, float to, float x) {
        float t = Mth.clamp((x - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The same puff in the same place each time the mesh is made. */
    private static int scramble(int x, int z, int level) {
        int h = x * 73428767 ^ z * 912931 ^ level * 19349663;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return h ^ h >>> 15;
    }

    private static float unit(int bits) {
        return (bits & 0xFF) / 255F;
    }
}
