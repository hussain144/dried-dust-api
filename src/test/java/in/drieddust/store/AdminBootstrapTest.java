package in.drieddust.store;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminBootstrapTest {
    @Test
    void rejectsBlankAdminCredentials() {
        assertThrows(IllegalArgumentException.class,
                () -> new AdminBootstrap(null, null, " ", "password"));
        assertThrows(IllegalArgumentException.class,
                () -> new AdminBootstrap(null, null, "admin@example.com", " "));
    }
}
