package dev.rudra.portfolio.controller.portfolio;

import dev.rudra.portfolio.entity.MediaAsset;
import dev.rudra.portfolio.security.CurrentAdmin;
import dev.rudra.portfolio.service.MediaStorageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/**
 * Serves uploaded images. Only names that this application generated and
 * registered in the database are resolved, and visitors only receive images
 * used by published content (administrators can see all, for previews).
 */
@Controller
public class MediaController {

    private final MediaStorageService media;

    public MediaController(MediaStorageService media) {
        this.media = media;
    }

    @GetMapping("/media/{name:[0-9a-f]{32}\\.(?:png|jpg|gif|webp)}")
    public ResponseEntity<Resource> serve(@PathVariable String name) {
        MediaAsset asset = media.findByStoredName(name).orElse(null);
        if (asset == null || !(CurrentAdmin.isAdmin() || media.isPublic(asset))) {
            return ResponseEntity.notFound().build();
        }
        Path path = media.resolveStored(asset.getStoredFilename());
        if (!Files.isRegularFile(path)) {
            return ResponseEntity.notFound().build();
        }
        CacheControl cache = CurrentAdmin.isAdmin() ? CacheControl.noStore()
                : CacheControl.maxAge(Duration.ofDays(7)).cachePublic();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(asset.getContentType()))
                .cacheControl(cache)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(path));
    }
}
