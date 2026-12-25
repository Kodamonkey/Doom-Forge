package dev.doomforge.grave.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.doomforge.DoomForge;
import dev.doomforge.grave.core.MapShade;
import dev.doomforge.grave.core.MapTiles;
import dev.doomforge.murk.Murk;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * The picture of the ground, one pixel per block, which wraps around ({@link MapTiles}). A few chunks are read
 * each tick and only their piece goes to the graphics card.
 */
final class MapTerrain {
    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "map_terrain");
    static final int SIZE = MapTiles.ACROSS * 16;
    /** Chunks from the player that the biggest map can show. */
    private static final int REACH = 6;
    /** Chunks not seen yet that are read in one tick: the whole map in about a second. */
    private static final int NEW_PER_TICK = 4;
    /** Above this many emptied squares the whole picture is sent at once. */
    private static final int MANY = 24;
    /** How far under a glass roof to look for something with a colour. */
    private static final int THROUGH_GLASS = 12;
    private static final int WATER_DEPTH = 9;
    /** The fog is asked for once every this many blocks. */
    private static final int MURK_STEP = 2;

    private final MapTiles tiles = new MapTiles();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final int[] heights = new int[17 * 17];
    @Nullable
    private DynamicTexture texture;
    @Nullable
    private ClientLevel level;
    private int emptied;

    /** Nothing may ask for the texture before: it would be looked for on disk. */
    boolean isReady() {
        return texture != null;
    }

    void forget() {
        tiles.clear();
        level = null;
    }

    /** @param radius chunks from the player that show now */
    void tick(ClientLevel now, int chunkX, int chunkZ, int radius) {
        if (texture == null) {
            texture = new DynamicTexture(SIZE, SIZE, false);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
            texture.setFilter(true, false);
        }
        if (level != now) {
            level = now;
            tiles.clear();
            texture.getPixels().fillRect(0, 0, SIZE, SIZE, abgr(MapShade.UNKNOWN));
            uploadAll();
        }
        emptied = 0;
        tiles.leaveBehind(chunkX, chunkZ, REACH, (column, row) -> {
            texture.getPixels().fillRect(column * 16, row * 16, 16, 16, abgr(MapShade.UNKNOWN));
            if (++emptied <= MANY) {
                upload(column, row);
            }
        });
        if (emptied > MANY) {
            uploadAll();
        }
        long time = now.getGameTime();
        for (int i = 0; i < NEW_PER_TICK; i++) {
            long chunk = tiles.missing(chunkX, chunkZ, radius, this::loaded);
            if (chunk == MapTiles.NONE) {
                if (i == 0) {
                    read(tiles.old(chunkX, chunkZ, radius, time, this::loaded), time);
                }
                break;
            }
            read(chunk, time);
        }
    }

    private boolean loaded(int x, int z) {
        return chunk(x, z) != null;
    }

    @Nullable
    private LevelChunk chunk(int x, int z) {
        return level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
    }

    private void read(long packed, long time) {
        if (packed == MapTiles.NONE) {
            return;
        }
        int chunkX = MapTiles.x(packed);
        int chunkZ = MapTiles.z(packed);
        LevelChunk chunk = chunk(chunkX, chunkZ);
        if (chunk == null) {
            return;
        }
        readHeights(chunk, chunk(chunkX - 1, chunkZ), chunk(chunkX, chunkZ - 1));
        boolean golden = Murk.golden(level);
        NativeImage image = texture.getPixels();
        int left = MapTiles.square(chunkX) * 16;
        int top = MapTiles.square(chunkZ) * 16;
        double murk = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int height = height(x, z);
                if (z % MURK_STEP == 0) {
                    murk = Murk.at(level, (chunkX << 4) + (x & -MURK_STEP) + 1, height + 1.5, (chunkZ << 4) + z + 1);
                }
                int color = MapShade.murk(color(chunk, x, z, height), murk, golden);
                image.setPixelRGBA(left + x, top + z, abgr(color));
            }
        }
        upload(left / 16, top / 16);
        tiles.read(chunkX, chunkZ, time);
    }

    /** Of this chunk and of the row before it on both sides, where the light comes from. */
    private void readHeights(LevelChunk chunk, @Nullable LevelChunk west, @Nullable LevelChunk north) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                heights[(z + 1) * 17 + x + 1] = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            }
        }
        for (int i = 0; i < 16; i++) {
            heights[(i + 1) * 17] = west == null ? height(0, i)
                    : west.getHeight(Heightmap.Types.MOTION_BLOCKING, 15, i);
            heights[i + 1] = north == null ? height(i, 0) : north.getHeight(Heightmap.Types.MOTION_BLOCKING, i, 15);
        }
    }

    private int height(int x, int z) {
        return heights[(z + 1) * 17 + x + 1];
    }

    private int color(LevelChunk chunk, int x, int z, int height) {
        pos.set(chunk.getPos().getMinBlockX() + x, height + 1, chunk.getPos().getMinBlockZ() + z);
        // Snow and carpets do not stop a body, so they are not in the height, but they are what shows.
        BlockState cover = chunk.getBlockState(pos);
        MapColor color = cover.isAir() ? MapColor.NONE : cover.getMapColor(level, pos);
        if (color == MapColor.NONE || color == MapColor.PLANT) {
            for (int down = 0; down < THROUGH_GLASS; down++) {
                pos.setY(height - down);
                BlockState state = chunk.getBlockState(pos);
                if (state.getFluidState().is(FluidTags.WATER)) {
                    return MapShade.water(depth(chunk));
                }
                if (state.getFluidState().is(FluidTags.LAVA)) {
                    return MapShade.lava();
                }
                color = state.getMapColor(level, pos);
                if (color != MapColor.NONE) {
                    break;
                }
            }
        }
        return color == MapColor.NONE ? MapShade.UNKNOWN
                : MapShade.land(color.col, height, height(x, z - 1), height(x - 1, z));
    }

    private int depth(LevelChunk chunk) {
        int depth = 1;
        while (depth < WATER_DEPTH && chunk.getFluidState(pos.move(0, -1, 0)).is(FluidTags.WATER)) {
            depth++;
        }
        return depth;
    }

    private void uploadAll() {
        texture.bind();
        texture.getPixels().upload(0, 0, 0, 0, 0, SIZE, SIZE, true, false, false, false);
    }

    private void upload(int column, int row) {
        texture.bind();
        texture.getPixels().upload(0, column * 16, row * 16, column * 16, row * 16, 16, 16, true, false, false, false);
    }

    private static int abgr(int rgb) {
        return FastColor.ABGR32.color(255, rgb & 0xFF, rgb >> 8 & 0xFF, rgb >> 16 & 0xFF);
    }
}
