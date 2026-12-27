package com.mealuet.create_originium_industry.schematic;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

/** Only the bundled example files can be exported. Never use a server's data pack as a local file source. */
public enum WorkshopBlueprint {
    REACTOR("reactor", "10 × 4 × 3", 55, 1),
    FUEL_LINE("fuel_line", "21 × 14 × 16", 399, 1),
    FACTORY("factory", "22 × 14 × 18", 608, 2),
    DISPATCH("dispatch", "22 × 14 × 18", 615, 2),
    STATION("station", "7 × 6 × 7", 63, 1),
    TWIN("twin", "33 × 14 × 18", 689, 2);

    private final String command;
    private final String size;
    private final int parts;
    private final int gunpowder;

    WorkshopBlueprint(String command, String size, int parts, int gunpowder) {
        this.command = command;
        this.size = size;
        this.parts = parts;
        this.gunpowder = gunpowder;
    }

    public String command() {
        return command;
    }

    public String size() {
        return size;
    }

    public int parts() {
        return parts;
    }

    public int gunpowder() {
        return gunpowder;
    }

    public String id() {
        return "originium_" + command;
    }

    public record Copy(Path file, boolean created) {}

    public Copy install(Path directory) throws IOException {
        String resource = "/data/" + CreateOriginiumIndustry.MODID + "/structure/example/" + id() + ".nbt";
        byte[] bytes;
        try (var stream = CreateOriginiumIndustry.class.getResourceAsStream(resource)) {
            if (stream == null) throw new FileNotFoundException(resource);
            bytes = stream.readAllBytes();
        }
        Files.createDirectories(directory);
        // Reserve the name with CREATE_NEW. Never replace someone's edited schematic.
        for (int n = 1; n <= 100; n++) {
            var path = directory.resolve(id() + (n == 1 ? "" : "-" + n) + ".nbt");
            try {
                Files.write(path, bytes, StandardOpenOption.CREATE_NEW);
                return new Copy(path, true);
            } catch (FileAlreadyExistsException taken) {
                if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) != bytes.length) continue;
                try (var saved = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
                    if (Arrays.equals(saved.readNBytes(bytes.length + 1), bytes)) return new Copy(path, false);
                }
            }
        }
        throw new FileAlreadyExistsException(id() + ".nbt");
    }
}
