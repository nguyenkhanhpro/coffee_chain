package com.coffeechain.module.storage;

import com.coffeechain.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class LocalFileStorageService implements FileStorageService {
    // Chi tin Content-Type nam trong danh sach nay, sau do doi chieu them chu ky (magic bytes)
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private final Path root;
    private final String baseUrl;

    public LocalFileStorageService(@Value("${app.upload.dir:./uploads}") String dir,
                                   @Value("${app.upload.base-url:/uploads}") String baseUrl) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @Override
    public String store(MultipartFile file, String folder) {
        String ext = EXTENSIONS.get(file.getContentType());
        if (ext == null) {
            throw new BadRequestException("file.type.invalid");
        }

        try (InputStream in = file.getInputStream()) {
            if (!matchesSignature(in.readNBytes(12), ext)) {
                throw new BadRequestException("file.content.invalid", ext.toUpperCase());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được file tải lên", e);
        }

        // Ten file do server tu sinh, khong bao gio dung ten file do client gui (chong path traversal)
        Path dir = root.resolve(folder).normalize();
        if (!dir.startsWith(root)) {
            throw new BadRequestException("file.folder.invalid");
        }
        String filename = UUID.randomUUID() + "." + ext;

        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(dir);
            Files.copy(in, dir.resolve(filename));
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được file", e);
        }
        return baseUrl + "/" + folder + "/" + filename;
    }

    @Override
    public void delete(String url) {
        if (url == null || !url.startsWith(baseUrl + "/")) {
            return;
        }
        Path target = root.resolve(url.substring(baseUrl.length() + 1)).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("Không xóa được file {}", target, e);
        }
    }

    private static boolean matchesSignature(byte[] h, String ext) {
        return switch (ext) {
            case "jpg" -> h.length >= 3
                    && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case "png" -> h.length >= 4
                    && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "webp" -> h.length >= 12
                    && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }
}