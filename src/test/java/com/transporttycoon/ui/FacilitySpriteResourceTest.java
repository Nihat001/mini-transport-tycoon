package com.transporttycoon.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HexFormat;

class FacilitySpriteResourceTest {
    @Test
    void steelMillSpriteResourceExistsAsPng() throws Exception {
        assertPngResourceExists("/assets/buildings/steel_mill.png");
    }

    @Test
    void bridgeTypeSpriteResourcesExistAsPng() throws Exception {
        String[] bridgeSprites = {
                "/assets/roads/bridgeWoodEW.png",
                "/assets/roads/bridgeWoodNS.png",
                "/assets/roads/bridgeStoneEW.png",
                "/assets/roads/bridgeStoneNS.png",
                "/assets/roads/bridgeSteelEW.png",
                "/assets/roads/bridgeSteelNS.png"
        };

        for (String bridgeSprite : bridgeSprites) {
            assertPngResourceExists(bridgeSprite);
        }
    }

    private void assertPngResourceExists(String resourcePath) throws Exception {
        try (InputStream stream = FacilitySpriteResourceTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(stream, resourcePath + " should exist");
            byte[] signature = stream.readNBytes(8);
            assertEquals("89504E470D0A1A0A", HexFormat.of().formatHex(signature).toUpperCase());
        }
    }
}
