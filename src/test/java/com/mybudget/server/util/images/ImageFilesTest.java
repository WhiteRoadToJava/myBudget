package com.mybudget.server.util.images;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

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
        Path expected = folder.toAbsolutePath().normalize().resolve("a.jpg");
        assertEquals(expected, ImageFiles.inside(folder, "a.jpg"));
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

    @Test
    void knowsTheFileOfAnImage() {
        assertEquals("u1_a.jpg", ImageFiles.filenameOf(Map.of("filename", " u1_a.jpg ", "url", "/api/x")));
        assertNull(ImageFiles.filenameOf(Map.of("filename", "", "url", "")));
        assertNull(ImageFiles.filenameOf(Map.of("url", "/api/x")));
        assertNull(ImageFiles.filenameOf(null));
    }

    @Test
    void namesTheFileAChangeTookOff() {
        Map<String, String> same = Map.of("filename", "u1_a.jpg");
        Map<String, String> other = Map.of("filename", "u1_b.jpg");
        Map<String, String> none = Map.of("filename", "", "url", "");
        assertNull(ImageFiles.replaced("u1_a.jpg", same));
        assertEquals("u1_a.jpg", ImageFiles.replaced("u1_a.jpg", other));
        assertEquals("u1_a.jpg", ImageFiles.replaced("u1_a.jpg", none));
        assertEquals("u1_a.jpg", ImageFiles.replaced("u1_a.jpg", null));
        assertNull(ImageFiles.replaced(null, other));
    }
}