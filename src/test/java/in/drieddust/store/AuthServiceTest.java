package in.drieddust.store;

import in.drieddust.store.ApiModels.MessageResponse;
import in.drieddust.store.ApiModels.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock JdbcTemplate jdbc;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @Mock EmailService emailService;
    @Mock Msg91VerificationService msg91Verification;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(jdbc, passwordEncoder, jwtService, emailService, msg91Verification);
    }

    @Test
    void registrationStoresOnlyTheHashOfItsVerificationToken() {
        String email = "shopper@example.com";
        when(jdbc.queryForObject("SELECT COUNT(*) FROM user_account WHERE email = ?", Integer.class, email))
                .thenReturn(0);
        when(passwordEncoder.encode("long-enough-password")).thenReturn("bcrypt-hash");
        when(jdbc.queryForObject(contains("INSERT INTO user_account"), eq(Long.class), eq(email), eq(email), eq("bcrypt-hash")))
                .thenReturn(12L);

        MessageResponse response = authService.register(new RegisterRequest(email, "long-enough-password"));

        ArgumentCaptor<String> rawToken = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> storedHash = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendVerification(eq(email), rawToken.capture());
        verify(jdbc).update(contains("INSERT INTO account_email_token"), eq(12L), storedHash.capture(),
                eq("VERIFY_EMAIL"), any(OffsetDateTime.class));
        assertEquals(64, storedHash.getValue().length());
        assertNotEquals(rawToken.getValue(), storedHash.getValue());
        assertEquals("We sent a verification link to your email address.", response.message());
    }
}
