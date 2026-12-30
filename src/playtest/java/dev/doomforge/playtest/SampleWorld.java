package dev.doomforge.playtest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;

/**
 * One of samples/worlds: a world packed by tools/pack_world.py, and the {@link WorldRecord} that the version that saved
 * it left of it. Only ever read.
 *
 * @param mark of its files as they were before playing
 */
record SampleWorld(String name, Path folder, CompoundTag saved, long mark) {
    private static final String WORLD = "world.zip";
    private static final String SAVED = "saved.snbt";

    /** Null if this is any other folder, such as a plain world. */
    @Nullable
    static SampleWorld in(Path folder) throws IOException {
        if (!Files.exists(folder.resolve(WORLD))) {
            return null;
        }
        try {
            return new SampleWorld(folder.getFileName().toString(), folder,
                    TagParser.parseTag(Files.readString(folder.resolve(SAVED))), mark(folder));
        } catch (CommandSyntaxException e) {
            throw new IOException(folder.resolve(SAVED) + " cannot be read", e);
        }
    }

    boolean untouched() {
        try {
            return mark(folder) == mark;
        } catch (IOException e) {
            return false;
        }
    }

    private static long mark(Path folder) throws IOException {
        CRC32 mark = new CRC32();
        for (String file : Arrays.asList(WORLD, SAVED)) {
            mark.update(Files.readAllBytes(folder.resolve(file)));
        }
        return mark.getValue();
    }

    void unpack(Path to) throws IOException {
        Path root = to.toAbsolutePath().normalize();
        try (InputStream file = Files.newInputStream(folder.resolve(WORLD)); ZipInputStream zip = new ZipInputStream(file)) {
            for (ZipEntry each = zip.getNextEntry(); each != null; each = zip.getNextEntry()) {
                Path copy = root.resolve(each.getName()).normalize();
                if (!copy.startsWith(root)) {
                    throw new IOException("outside of the world: " + each.getName());
                }
                if (each.isDirectory()) {
                    Files.createDirectories(copy);
                } else {
                    Files.createDirectories(copy.getParent());
                    Files.copy(zip, copy);
                }
            }
        }
    }
}
