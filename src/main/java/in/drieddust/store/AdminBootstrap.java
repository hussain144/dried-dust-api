package in.drieddust.store;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminBootstrap(JdbcTemplate jdbc, PasswordEncoder passwordEncoder,
                          @Value("${app.admin.email}") String email,
                          @Value("${app.admin.password}") String password) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase();
        this.password = password;
        if (this.email.isBlank() || this.password.isBlank()) {
            throw new IllegalArgumentException("Admin email and password must be configured.");
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM user_account WHERE email = ?", Integer.class, email) == 0) {
            jdbc.update("""
                    INSERT INTO user_account (login_identifier, email, password_hash, role, email_verified)
                    VALUES (?, ?, ?, 'ADMIN', TRUE)
                    """, email, email, passwordEncoder.encode(password));
        }
        jdbc.update("""
                UPDATE user_account SET login_identifier = ?, email_verified = TRUE
                WHERE email = ? AND role = 'ADMIN'
                """, email, email);
    }
}
