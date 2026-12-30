package dev.doomforge.saga.core;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A packed world of samples/worlds, read without the game: tests have no Minecraft at hand. Knows only as much of the
 * format of its files as it takes to turn them into {@link Page pages}.
 */
record SavedWorld(String name) {
    private Path zip() {
        return Path.of("samples", "worlds", name, "world.zip");
    }

    /** Empty if the world has no such file. */
    Page file(String path) throws IOException {
        try (ZipFile zip = new ZipFile(zip().toFile())) {
            ZipEntry entry = zip.getEntry(path);
            if (entry == null) {
                return Page.EMPTY;
            }
            byte[] bytes;
            try (InputStream in = new GZIPInputStream(zip.getInputStream(entry))) {
                bytes = in.readAllBytes();
            }
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
            int type = in.readUnsignedByte();
            in.readUTF();
            return (Page) value(in, type);
        }
    }

    /** What the only player of the world carries with them, where Minecraft reads it from. */
    Page player() throws IOException {
        return file("level.dat").page("Data").orElseThrow().page("Player").orElseThrow();
    }

    private static Object value(DataInputStream in, int type) throws IOException {
        return switch (type) {
            case 1 -> in.readByte();
            case 2 -> in.readShort();
            case 3 -> in.readInt();
            case 4 -> in.readLong();
            case 5 -> in.readFloat();
            case 6 -> in.readDouble();
            case 7 -> many(in, 1);
            case 8 -> in.readUTF();
            case 9 -> many(in, in.readUnsignedByte());
            case 10 -> {
                Map<String, Object> values = new LinkedHashMap<>();
                for (int each = in.readUnsignedByte(); each != 0; each = in.readUnsignedByte()) {
                    values.put(in.readUTF(), value(in, each));
                }
                yield new Page(values);
            }
            case 11 -> many(in, 3);
            case 12 -> many(in, 4);
            default -> throw new IOException("tag " + type);
        };
    }

    private static List<Object> many(DataInputStream in, int type) throws IOException {
        int count = in.readInt();
        List<Object> all = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            all.add(value(in, type));
        }
        return all;
    }
}
