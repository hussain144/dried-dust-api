package in.drieddust.store;

import in.drieddust.store.ApiModels.ImageResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/admin/images")
public class ImageUploadController {
    private final ImageUploadService images;

    public ImageUploadController(ImageUploadService images) {
        this.images = images;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImageResponse upload(@RequestPart("file") MultipartFile file) throws IOException {
        return images.upload(file);
    }
}
