package in.drieddust.store;

import in.drieddust.store.ApiModels.StoreSettings;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class StoreSettingsService {
    private final JdbcTemplate jdbc;

    public StoreSettingsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public StoreSettings get() {
        return jdbc.queryForObject("SELECT delivery_charge, free_delivery_threshold FROM store_settings WHERE id = 1",
                (rs, row) -> new StoreSettings(rs.getBigDecimal("delivery_charge"), rs.getBigDecimal("free_delivery_threshold")));
    }

    public StoreSettings update(StoreSettings settings) {
        if (settings.deliveryCharge().compareTo(BigDecimal.valueOf(100_000)) > 0
                || settings.freeDeliveryThreshold().compareTo(BigDecimal.valueOf(100_000)) > 0) {
            throw new IllegalArgumentException("Delivery amounts must be less than ₹100,000.");
        }
        jdbc.update("UPDATE store_settings SET delivery_charge = ?, free_delivery_threshold = ? WHERE id = 1",
                settings.deliveryCharge(), settings.freeDeliveryThreshold());
        return get();
    }
}
