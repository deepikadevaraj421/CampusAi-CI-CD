package com.campusone.service;

import com.campusone.exception.ApiException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {
    private final Path root;
    private static final Set<String> ALLOWED_EXT = Set.of(".pdf", ".ppt", ".pptx", ".doc", ".docx", ".png", ".jpg", ".jpeg");

    public FileStorageService(@Value("${app.upload.dir:uploads}") String dir) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
    }

    public String save(MultipartFile file, String subdir) {
        return save(file, subdir, ALLOWED_EXT, 0xF00000L);
    }

    public String save(MultipartFile file, String subdir, Set<String> allowedExt, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("File is empty");
        }
        if (maxBytes > 0L && file.getSize() > maxBytes) {
            throw ApiException.badRequest("File too large (max " + maxBytes / 0x100000L + " MB)");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')).toLowerCase() : "";
        if (!allowedExt.contains(ext)) {
            throw ApiException.badRequest("File type not allowed: " + (ext.isEmpty() ? "(none)" : ext));
        }
        try {
            Path dir = root.resolve(subdir).normalize();
            if (!dir.startsWith(root)) {
                throw ApiException.badRequest("Invalid path");
            }
            Files.createDirectories(dir);
            String stored = UUID.randomUUID() + ext;
            Path target = dir.resolve(stored).normalize();
            if (!target.startsWith(root)) {
                throw ApiException.badRequest("Invalid path");
            }
            file.transferTo(target);
            return subdir + "/" + stored;
        } catch (IOException e) {
            throw ApiException.badRequest("Could not store file: " + e.getMessage());
        }
    }

    public Resource load(String relativePath) {
        try {
            Path p = root.resolve(relativePath).normalize();
            if (!p.startsWith(root)) {
                throw ApiException.notFound("File not found");
            }
            UrlResource res = new UrlResource(p.toUri());
            if (!res.exists()) {
                throw ApiException.notFound("File not found");
            }
            return res;
        } catch (Exception e) {
            throw ApiException.notFound("File not found");
        }
    }

    public void delete(String relativePath) {
        try {
            Path p = root.resolve(relativePath).normalize();
            if (p.startsWith(root)) {
                Files.deleteIfExists(p);
            }
        } catch (IOException ignored) {
        }
    }
}
