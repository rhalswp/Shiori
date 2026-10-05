package com.shiori.global.storage;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Map;

@Component
public class ImageContentValidator {

    private static final int MAX_LONG_SIDE = 1920;
    private static final int MAX_SHORT_SIDE = 1080;
    private static final long MAX_PIXEL_COUNT =
            1920L * 1080L;
    private static final long MAX_PROFILE_PIXEL_COUNT =
            4096L * 4096L;

    private static final Map<String, String> EXPECTED_FORMATS =
            Map.of(
                    "image/jpeg", "JPEG",
                    "image/png", "PNG",
                    "image/webp", "WebP"
            );

    public boolean isValid(MultipartFile file) {
        return validate(file, true);
    }

    public boolean isValidImageContent(
            MultipartFile file
    ) {
        return validate(file, false);
    }

    private boolean validate(
            MultipartFile file,
            boolean validateDimensions
    ) {
        String expectedFormat =
                EXPECTED_FORMATS.get(file.getContentType());

        if (expectedFormat == null) {
            return false;
        }

        try (
                InputStream inputStream =
                        file.getInputStream();
                ImageInputStream imageInput =
                        ImageIO.createImageInputStream(
                                inputStream
                        )
        ) {
            if (imageInput == null) {
                return false;
            }

            Iterator<ImageReader> readers =
                    ImageIO.getImageReaders(imageInput);

            if (!readers.hasNext()) {
                return false;
            }

            ImageReader reader = readers.next();

            try {
                if (!expectedFormat.equalsIgnoreCase(
                        reader.getFormatName()
                )) {
                    return false;
                }

                reader.setInput(imageInput, true, true);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0) {
                    return false;
                }

                long pixelCount = (long) width * height;

                if (!validateDimensions
                        && pixelCount
                        > MAX_PROFILE_PIXEL_COUNT) {
                    return false;
                }

                if (validateDimensions
                        && !hasAllowedDimensions(
                        width,
                        height
                )) {
                    return false;
                }

                BufferedImage image = reader.read(0);

                return image != null;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException exception) {
            return false;
        }
    }

    private boolean hasAllowedDimensions(
            int width,
            int height
    ) {
        int longSide = Math.max(width, height);
        int shortSide = Math.min(width, height);
        long pixelCount = (long) width * height;

        return longSide <= MAX_LONG_SIDE
                && shortSide <= MAX_SHORT_SIDE
                && pixelCount <= MAX_PIXEL_COUNT;
    }
}