package com.campusone.controller;

import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.service.ContentService;
import com.campusone.service.CurrentUserService;
import com.campusone.service.FileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {
    private final FileStorageService fileStorageService;
    private final ContentService contentService;
    private final CurrentUserService currentUserService;

    @GetMapping("/**")
    public ResponseEntity<Resource> get(HttpServletRequest request) {
        String full = request.getRequestURI().substring("/api/files/".length());
        if (full.startsWith("materials/")) {
            throw ApiException.notFound("Use the material download endpoint");
        }
        Resource res = this.fileStorageService.load(full);
        String fileName = full.substring(full.lastIndexOf('/') + 1);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(this.guessContentType(fileName)))
                .header("Content-Disposition", "inline; filename=\"" + fileName + "\"")
                .body(res);
    }

    @GetMapping("/material/{id}")
    public ResponseEntity<Resource> material(@PathVariable Long id) {
        User user = this.currentUserService.current();
        String path = this.contentService.materialPath(user, id);
        Resource res = this.fileStorageService.load(path);
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(this.guessContentType(fileName)))
                .header("Content-Disposition", "attachment; filename=\"" + fileName + "\"")
                .body(res);
    }

    private String guessContentType(String name) {
        String n = name.toLowerCase();
        if (n.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (n.endsWith(".ppt") || n.endsWith(".pptx")) {
            return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        }
        if (n.endsWith(".doc") || n.endsWith(".docx")) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }
        if (n.endsWith(".png")) {
            return "image/png";
        }
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        return "application/octet-stream";
    }
}
