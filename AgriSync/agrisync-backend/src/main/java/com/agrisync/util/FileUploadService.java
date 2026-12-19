package com.agrisync.util;

import com.agrisync.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class FileUploadService {
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Map<String, String> EXT_BY_TYPE = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );
    private final Path rootDir;

    public FileUploadService(@Value("${agrisync.upload.dir:./uploads}") String uploadDir) {
        this.rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String saveImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Only JPG, PNG, and WebP images are allowed.");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BadRequestException("Image must be 5 MB or smaller.");
        }
        validateMagicBytes(file, contentType.toLowerCase());
        try {
            Files.createDirectories(rootDir);
            String filename = UUID.randomUUID() + EXT_BY_TYPE.get(contentType.toLowerCase());
            Path target = rootDir.resolve(filename).normalize();
            if (!target.startsWith(rootDir + java.io.File.separator) && !target.getParent().equals(rootDir)) {
                throw new BadRequestException("Invalid upload path.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/api/uploads/" + filename;
        } catch (IOException e) {
            throw new BadRequestException("Could not store uploaded image.");
        }
    }

    public Path resolveSafe(String filename) {
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new BadRequestException("Invalid file name.");
        }
        Path target = rootDir.resolve(filename).normalize();
        if (!target.startsWith(rootDir + java.io.File.separator)) {
            throw new BadRequestException("Invalid file path.");
        }
        return target;
    }

    private void validateMagicBytes(MultipartFile file, String contentType) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(12);
            boolean ok = switch (contentType) {
                case "image/jpeg" -> header.length >= 3 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                case "image/png" -> header.length >= 4 && (header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47;
                case "image/webp" -> header.length >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                        && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
                default -> false;
            };
            if (!ok) {
                throw new BadRequestException("Uploaded file content does not match its declared image type.");
            }
        } catch (IOException e) {
            throw new BadRequestException("Could not verify uploaded image.");
        }
    }
}
