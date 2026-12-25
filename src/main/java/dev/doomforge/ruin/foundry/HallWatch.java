package dev.doomforge.ruin.foundry;

import dev.doomforge.DoomForge;
import dev.doomforge.rival.Arena;
import dev.doomforge.rival.Guardian;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Notices when the guardian of a foundry dies in his hall. */
final class HallWatch {
    /** Of another part of the mod: only its name is known here. */
    static final ResourceLocation GUARDIAN = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "gorm");
    /** The hall is less than three chunks across. */
    private static final int CHUNKS = 3;

    private HallWatch() {
    }

    static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level() instanceof ServerLevel level && BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).equals(GUARDIAN)) {
            // Wherever he fell: his walls are those of his hall.
            Arena arena = dead instanceof Guardian guardian ? guardian.arena() : null;
            release(level, arena != null ? arena.centre() : dead.blockPosition());
        }
    }

    /** Loosens the hall that place is in. Returns whether there was one. */
    static boolean release(ServerLevel level, BlockPos at) {
        int chunkX = SectionPos.blockToSectionCoord(at.getX());
        int chunkZ = SectionPos.blockToSectionCoord(at.getZ());
        for (int x = chunkX - CHUNKS; x <= chunkX + CHUNKS; x++) {
            for (int z = chunkZ - CHUNKS; z <= chunkZ + CHUNKS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof FoundryDoorEntity door && door.holds(at)) {
                        door.release(level);
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
