package com.transporttycoon.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HexFormat;

class FacilitySpriteResourceTest {
    @Test
    void steelMillSpriteResourceExistsAsPng() throws Exception {
        try (InputStream stream = FacilitySpriteResourceTest.class
                .getResourceAsStream("/assets/buildings/steel_mill.png")) {
            assertNotNull(stream, "Steel Mill sprite resource should exist");

            byte[] signature = stream.readNBytes(8);
            assertEquals("89504E470D0A1A0A", HexFormat.of().formatHex(signature).toUpperCase());
        }
    }
}
