package com.shiori.global.storage;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageContentValidatorTest {

    private final ImageContentValidator validator =
            new ImageContentValidator();

    @Test
    void acceptsValidPngImage() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "review.png",
                "image/png",
                createPng()
        );

        assertTrue(validator.isValid(file));
    }

    @Test
    void rejectsTextDisguisedAsPng() {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "fake.png",
                "image/png",
                "this is not an image".getBytes()
        );

        assertFalse(validator.isValid(file));
    }

    @Test
    void rejectsPngDisguisedAsJpeg() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "fake.jpg",
                "image/jpeg",
                createPng()
        );

        assertFalse(validator.isValid(file));
    }

    @Test
    void rejectsCorruptedPng() {
        byte[] corruptedPng = {
                (byte) 0x89,
                0x50,
                0x4E,
                0x47,
                0x0D,
                0x0A,
                0x1A,
                0x0A
        };

        MockMultipartFile file = new MockMultipartFile(
                "files",
                "broken.png",
                "image/png",
                corruptedPng
        );

        assertFalse(validator.isValid(file));
    }

    @Test
    void registersWebpImageReader() {
        assertTrue(
                ImageIO.getImageReadersByFormatName("webp")
                        .hasNext()
        );
    }
    @Test
    void acceptsPortraitFhdImage() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "portrait.png",
                "image/png",
                createPng(1080, 1920)
        );

        assertTrue(validator.isValid(file));
    }

    @Test
    void rejectsOversizedImage() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "oversized.png",
                "image/png",
                createPng(1921, 1080)
        );

        assertFalse(validator.isValid(file));
    }

    @Test
    void acceptsLargeProfileImageContent()
            throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "profile.png",
                "image/png",
                createPng(1921, 1080)
        );

        assertTrue(
                validator.isValidImageContent(file)
        );
    }

    @Test
    void rejectsProfileImageOverPixelLimit()
            throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "large-profile.png",
                "image/png",
                createCompactPng(4097, 4097)
        );

        assertFalse(
                validator.isValidImageContent(file)
        );
    }

    private byte[] createPng() throws IOException {
        return createPng(2, 2);
    }

    private byte[] createPng(
            int width,
            int height
    ) throws IOException {
        BufferedImage image = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_INT_RGB
        );

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        ImageIO.write(image, "png", output);

        return output.toByteArray();
    }

    private byte[] createCompactPng(
            int width,
            int height
    ) throws IOException {
        BufferedImage image = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_BYTE_BINARY
        );

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        ImageIO.write(image, "png", output);

        return output.toByteArray();
    }
}