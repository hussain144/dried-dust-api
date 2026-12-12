package in.drieddust.store;

import in.drieddust.store.ApiModels.StoreSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class StoreSettingsServiceTest {
    @Mock JdbcTemplate jdbc;

    @Test
    void rejectsOutOfRangeAmountsBeforeDatabaseAccess() {
        StoreSettingsService service = new StoreSettingsService(jdbc);

        assertThrows(IllegalArgumentException.class, () -> service.update(
                new StoreSettings(new BigDecimal("100000.01"), BigDecimal.ZERO)));
        verifyNoInteractions(jdbc);
    }
}
