package in.drieddust.store;

import in.drieddust.store.ApiModels.ImageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Service
public class ImageUploadService {
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp");

    private final Path uploadDirectory;

    public ImageUploadService(@Value("${app.storage.upload-dir}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    public ImageResponse upload(MultipartFile file) throws IOException {
        String extension = EXTENSIONS.get(file.getContentType());
        if (file.isEmpty() || file.getSize() > 5 * 1024 * 1024 || extension == null) {
            throw new IllegalArgumentException("Upload a JPG, PNG or WebP image smaller than 5 MB.");
        }
        Files.createDirectories(uploadDirectory);
        String filename = UUID.randomUUID() + extension;
        Path destination = uploadDirectory.resolve(filename).normalize();
        if (!destination.getParent().equals(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid image filename.");
        }
        file.transferTo(destination);
        return new ImageResponse("/uploads/" + filename);
    }
}
