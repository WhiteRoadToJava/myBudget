package com.mybudget.server.util.images;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ImageFilesTest {

    private static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) out[i] = (byte) values[i];
        return out;
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }

    @Test
    void knowsImagesByTheirBytes() {
        assertEquals("jpg", ImageFiles.extensionOf(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 0x10)));
        assertEquals("png", ImageFiles.extensionOf(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)));
        assertEquals("gif", ImageFiles.extensionOf(ascii("GIF89a....")));
        assertEquals("webp", ImageFiles.extensionOf(ascii("RIFF\0\0\0\0WEBPVP8 ")));
        assertEquals("heic", ImageFiles.extensionOf(ascii("\0\0\0\u0018ftypheic\0\0\0\0")));
    }

    @Test
    void refusesWhatIsNotAnImage() {
        assertNull(ImageFiles.extensionOf(ascii("<html><script>")));
        assertNull(ImageFiles.extensionOf(ascii("%PDF-1.7")));
        assertNull(ImageFiles.extensionOf(bytes(0xFF, 0xD8)));
        assertNull(ImageFiles.extensionOf(null));
    }

    @Test
    void keepsNamesInsideTheFolder() {
        Path folder = Path.of("/app/uploads");
        assertEquals(Path.of("/app/uploads/a.jpg"), ImageFiles.inside(folder, "a.jpg"));
        assertNull(ImageFiles.inside(folder, "../etc/passwd"));
        assertNull(ImageFiles.inside(folder, "x/a.jpg"));
        assertNull(ImageFiles.inside(folder, ""));
    }

    @Test
    void namesStartWithTheOwner() {
        String name = ImageFiles.nameFor("u1", "abc", "png");
        assertEquals("u1_abc.png", name);
        assertTrue(ImageFiles.namedFor(name, "u1"));
        assertFalse(ImageFiles.namedFor(name, "u2"));
        assertFalse(ImageFiles.namedFor("u12_abc.png", "u1"));
    }
}