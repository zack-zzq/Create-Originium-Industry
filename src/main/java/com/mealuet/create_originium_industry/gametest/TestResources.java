package com.mealuet.create_originium_industry.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mealuet.create_originium_industry.CreateOriginiumIndustry;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Read shipped data from a dedicated test server, without client model or graphics classes. */
final class TestResources {
    static final String ASSETS = "/assets/create_originium_industry/";

    private TestResources() {}

    private static InputStream open(String resource) {
        InputStream in = CreateOriginiumIndustry.class.getResourceAsStream(resource);
        if (in == null) {
            throw new IllegalStateException("Missing " + resource);
        }
        return in;
    }

    static JsonObject readJson(String resource) {
        try (var reader = new InputStreamReader(open(resource), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(resource, e);
        }
    }

    record PngSize(int width, int height) {}

    static PngSize pngSize(String resource) {
        try (var stream = new DataInputStream(open(resource))) {
            if (stream.readLong() != 0x89504E470D0A1A0AL || stream.readInt() != 13 || stream.readInt() != 0x49484452) {
                throw new IllegalStateException("Invalid PNG header in " + resource);
            }
            return new PngSize(stream.readInt(), stream.readInt());
        } catch (IOException e) {
            throw new IllegalStateException(resource, e);
        }
    }
}
