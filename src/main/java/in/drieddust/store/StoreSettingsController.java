package in.drieddust.store;

import in.drieddust.store.ApiModels.StoreSettings;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class StoreSettingsController {
    private final StoreSettingsService settings;

    public StoreSettingsController(StoreSettingsService settings) {
        this.settings = settings;
    }

    @GetMapping
    public StoreSettings get() {
        return settings.get();
    }

    @PutMapping
    public StoreSettings update(@Valid @RequestBody StoreSettings request) {
        return settings.update(request);
    }
}
