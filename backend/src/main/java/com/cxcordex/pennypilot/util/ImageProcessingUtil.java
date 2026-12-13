package com.cxcordex.pennypilot.util;

import com.cxcordex.pennypilot.exception.BadRequestException;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Set;

public final class ImageProcessingUtil {

    private static final long MAX_RAW_BYTES = 2L * 1024 * 1024;
    private static final int MAX_STORED_BYTES = 38_000;
    private static final int MAX_DIMENSION = 200;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png"
    );

    private ImageProcessingUtil() {
    }

    public static byte[] validateAndCompressProfileImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload.");
        }
        if (file.getSize() > MAX_RAW_BYTES) {
            throw new BadRequestException("Profile image must not exceed 2 MB.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Only JPEG and PNG images are supported.");
        }

        try {
            byte[] rawBytes = file.getBytes();
            if (!hasValidImageSignature(rawBytes)) {
                throw new BadRequestException("Invalid image file content.");
            }

            BufferedImage original = ImageIO.read(new ByteArrayInputStream(rawBytes));
            if (original == null || original.getWidth() <= 0 || original.getHeight() <= 0) {
                throw new BadRequestException("Unable to decode uploaded image.");
            }

            BufferedImage resized = resizeAndFlattenToRgb(original);
            byte[] encoded = encodeAsJpeg(resized, 0.80f);
            if (encoded.length > MAX_STORED_BYTES) {
                encoded = encodeAsJpeg(resized, 0.55f);
            }
            if (encoded.length > MAX_STORED_BYTES) {
                throw new BadRequestException("Compressed profile image is still too large. Please use a simpler image.");
            }
            return encoded;
        } catch (IOException ex) {
            throw new BadRequestException("Failed to process the uploaded image.");
        }
    }

    private static boolean hasValidImageSignature(byte[] bytes) {
        if (bytes.length < 8) {
            return false;
        }
        // JPEG magic: FF D8 FF
        boolean isJpeg = (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
        // PNG magic: 89 50 4E 47 0D 0A 1A 0A
        boolean isPng = (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;
        return isJpeg || isPng;
    }

    private static BufferedImage resizeAndFlattenToRgb(BufferedImage source) {
        int srcW = source.getWidth();
        int srcH = source.getHeight();
        double scale = Math.min(1.0, (double) MAX_DIMENSION / Math.max(srcW, srcH));
        int targetW = Math.max(1, (int) Math.round(srcW * scale));
        int targetH = Math.max(1, (int) Math.round(srcH * scale));

        BufferedImage output = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = output.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, targetW, targetH);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.drawImage(source, 0, 0, targetW, targetH, null);
        g2d.dispose();
        return output;
    }

    private static byte[] encodeAsJpeg(BufferedImage image, float quality) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            ImageIO.write(image, "jpg", out);
            return out.toByteArray();
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }
}
