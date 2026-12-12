package in.drieddust.store;

import in.drieddust.store.ApiModels.ImageResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageUploadServiceTest {
    @TempDir Path uploadDirectory;

    @Test
    void storesAllowedImagesAndReturnsTheirPublicUrl() throws Exception {
        byte[] content = {1, 2, 3};
        ImageUploadService service = new ImageUploadService(uploadDirectory.toString());

        ImageResponse response = service.upload(new MockMultipartFile(
                "file", "product.png", "image/png", content));

        assertTrue(response.url().matches("/uploads/[0-9a-f-]+\\.png"));
        String filename = response.url().substring("/uploads/".length());
        assertArrayEquals(content, Files.readAllBytes(uploadDirectory.resolve(filename)));
    }

    @Test
    void rejectsUnsupportedImageTypes() {
        ImageUploadService service = new ImageUploadService(uploadDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file", "product.svg", "image/svg+xml", new byte[]{1});

        assertThrows(IllegalArgumentException.class, () -> service.upload(file));
    }
}
