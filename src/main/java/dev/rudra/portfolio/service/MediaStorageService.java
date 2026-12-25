package dev.rudra.portfolio.service;

import dev.rudra.portfolio.config.PortfolioProperties;
import dev.rudra.portfolio.entity.MediaAsset;
import dev.rudra.portfolio.exception.InvalidUploadException;
import dev.rudra.portfolio.repository.MediaAssetRepository;
import dev.rudra.portfolio.repository.PortfolioProfileRepository;
import dev.rudra.portfolio.repository.ProjectImageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Stores administrator-uploaded images outside the application, under random
 * server-generated names. The file type is decided from the actual bytes
 * (magic numbers plus a real image decode), never from the client's filename
 * or Content-Type, so scripts, SVG, HTML or executables cannot be uploaded.
 */
@Service
public class MediaStorageService {

    private static final Logger log = LoggerFactory.getLogger(MediaStorageService.class);

    /** Only names this service generates are ever resolved to a path. */
    public static final Pattern STORED_NAME = Pattern.compile("[0-9a-f]{32}\\.(png|jpg|gif|webp)");

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp");

    enum ImageKind {
        PNG("image/png", "png"), JPEG("image/jpeg", "jpg"), GIF("image/gif", "gif"), WEBP("image/webp", "webp");

        final String contentType;
        final String extension;

        ImageKind(String contentType, String extension) {
            this.contentType = contentType;
            this.extension = extension;
        }
    }

    private final MediaAssetRepository assets;
    private final ProjectImageRepository projectImages;
    private final PortfolioProfileRepository profiles;
    private final PortfolioProperties.Media settings;
    private final Path root;

    public MediaStorageService(MediaAssetRepository assets, ProjectImageRepository projectImages,
                               PortfolioProfileRepository profiles, PortfolioProperties properties) {
        this.assets = assets;
        this.projectImages = projectImages;
        this.profiles = profiles;
        this.settings = properties.media();
        this.root = Path.of(settings.storageDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot create media directory " + root, ex);
        }
    }

    @Transactional
    public MediaAsset store(MultipartFile file, String altText, String uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw new InvalidUploadException("Choose an image file to upload.");
        }
        if (file.getSize() > settings.maxFileSizeBytes()) {
            throw new InvalidUploadException("Images must be " + (settings.maxFileSizeBytes() / (1024 * 1024)) + " MB or smaller.");
        }
        String original = sanitizeOriginalName(file.getOriginalFilename());
        String extension = extensionOf(original);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidUploadException("Only PNG, JPEG, GIF or WebP images are accepted.");
        }
        byte[] bytes;
        try (InputStream in = file.getInputStream()) {
            bytes = in.readNBytes((int) settings.maxFileSizeBytes() + 1);
        } catch (IOException ex) {
            throw new InvalidUploadException("The upload could not be read.");
        }
        if (bytes.length > settings.maxFileSizeBytes()) {
            throw new InvalidUploadException("Images must be " + (settings.maxFileSizeBytes() / (1024 * 1024)) + " MB or smaller.");
        }
        ImageKind kind = detect(bytes)
                .orElseThrow(() -> new InvalidUploadException("The file content is not a supported image."));
        if (!kind.extension.equals(extension) && !(kind == ImageKind.JPEG && extension.equals("jpeg"))) {
            throw new InvalidUploadException("The file extension does not match its content.");
        }
        int[] size = dimensions(bytes, kind);

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + kind.extension;
        Path target = resolveStored(storedName);
        try {
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not store upload", ex);
        }
        // If the surrounding transaction rolls back, remove the orphaned file.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        deleteFileQuietly(storedName);
                    }
                }
            });
        }
        MediaAsset asset = new MediaAsset(storedName, original, kind.contentType, bytes.length,
                size == null ? null : size[0], size == null ? null : size[1],
                altText == null || altText.isBlank() ? null : altText.strip(), uploadedBy);
        return assets.save(asset);
    }

    /** Deletes the database record now and the file after commit. */
    @Transactional
    public void delete(MediaAsset asset) {
        String name = asset.getStoredFilename();
        assets.delete(asset);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteFileQuietly(name);
                }
            });
        } else {
            deleteFileQuietly(name);
        }
    }

    @Transactional(readOnly = true)
    public Optional<MediaAsset> findByStoredName(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            return Optional.empty();
        }
        return assets.findByStoredFilename(storedName);
    }

    /** Public visitors may only fetch images in use by published content. */
    @Transactional(readOnly = true)
    public boolean isPublic(MediaAsset asset) {
        boolean isPortrait = profiles.findById(1L)
                .map(p -> p.getProfileImage() != null && p.getProfileImage().getId().equals(asset.getId()))
                .orElse(false);
        return isPortrait || projectImages.isUsedByPublishedProject(asset.getId());
    }

    public Path resolveStored(String storedName) {
        if (!STORED_NAME.matcher(storedName).matches()) {
            throw new InvalidUploadException("Invalid media name");
        }
        Path path = root.resolve(storedName).normalize();
        if (!path.startsWith(root)) {
            throw new InvalidUploadException("Invalid media path");
        }
        return path;
    }

    private void deleteFileQuietly(String storedName) {
        try {
            Files.deleteIfExists(resolveStored(storedName));
        } catch (IOException | RuntimeException ex) {
            log.warn("Could not delete media file {}", storedName, ex);
        }
    }

    static Optional<ImageKind> detect(byte[] b) {
        if (startsWith(b, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return Optional.of(ImageKind.PNG);
        }
        if (startsWith(b, 0xFF, 0xD8, 0xFF)) {
            return Optional.of(ImageKind.JPEG);
        }
        if (startsWith(b, 'G', 'I', 'F', '8')) {
            return Optional.of(ImageKind.GIF);
        }
        if (b.length >= 12 && startsWith(b, 'R', 'I', 'F', 'F')
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of(ImageKind.WEBP);
        }
        return Optional.empty();
    }

    /** Decodes the header with ImageIO; rejects files that claim to be images but do not parse. */
    private int[] dimensions(byte[] bytes, ImageKind kind) {
        if (kind == ImageKind.WEBP) {
            return webpDimensions(bytes);
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                throw new InvalidUploadException("The image could not be decoded.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > settings.maxImageDimension() || height > settings.maxImageDimension()) {
                    throw new InvalidUploadException("Image dimensions must be between 1 and " + settings.maxImageDimension() + " pixels.");
                }
                return new int[]{width, height};
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new InvalidUploadException("The image could not be decoded.");
        }
    }

    /** Reads WebP canvas size from VP8/VP8L/VP8X headers (JDK ImageIO has no WebP reader). */
    private int[] webpDimensions(byte[] b) {
        if (b.length < 30) {
            throw new InvalidUploadException("The image could not be decoded.");
        }
        String chunk = new String(b, 12, 4, java.nio.charset.StandardCharsets.US_ASCII);
        int w;
        int h;
        switch (chunk) {
            case "VP8X" -> {
                w = 1 + ((b[24] & 0xFF) | (b[25] & 0xFF) << 8 | (b[26] & 0xFF) << 16);
                h = 1 + ((b[27] & 0xFF) | (b[28] & 0xFF) << 8 | (b[29] & 0xFF) << 16);
            }
            case "VP8 " -> {
                w = ((b[26] & 0xFF) | (b[27] & 0xFF) << 8) & 0x3FFF;
                h = ((b[28] & 0xFF) | (b[29] & 0xFF) << 8) & 0x3FFF;
            }
            case "VP8L" -> {
                int bits = (b[21] & 0xFF) | (b[22] & 0xFF) << 8 | (b[23] & 0xFF) << 16 | (b[24] & 0xFF) << 24;
                w = (bits & 0x3FFF) + 1;
                h = ((bits >> 14) & 0x3FFF) + 1;
            }
            default -> throw new InvalidUploadException("The image could not be decoded.");
        }
        if (w <= 0 || h <= 0 || w > settings.maxImageDimension() || h > settings.maxImageDimension()) {
            throw new InvalidUploadException("Image dimensions must be between 1 and " + settings.maxImageDimension() + " pixels.");
        }
        return new int[]{w, h};
    }

    private static boolean startsWith(byte[] bytes, int... prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if ((bytes[i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    static String sanitizeOriginalName(String name) {
        if (name == null || name.isBlank()) {
            return "upload";
        }
        String base = name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1);
        base = base.replaceAll("[^A-Za-z0-9._ -]", "_");
        return base.length() > 200 ? base.substring(base.length() - 200) : base;
    }

    static String extensionOf(String name) {
        String[] parts = name.toLowerCase(Locale.ROOT).split("\\.");
        if (parts.length < 2) {
            return "";
        }
        // Reject double extensions that hide executables, e.g. "photo.php.png" or "a.exe.jpg".
        boolean suspicious = Arrays.stream(parts, 1, parts.length - 1)
                .anyMatch(p -> p.matches("php\\d?|phtml|jsp|jspx|asp|aspx|exe|sh|bat|cmd|js|html?|svg|jar|war|py|pl|cgi"));
        return suspicious ? "" : parts[parts.length - 1];
    }
}
