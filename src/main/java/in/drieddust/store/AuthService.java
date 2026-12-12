package in.drieddust.store;

import in.drieddust.store.ApiModels.AuthResponse;
import in.drieddust.store.ApiModels.MessageResponse;
import in.drieddust.store.ApiModels.RegisterRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final Msg91VerificationService msg91Verification;

    public AuthService(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, JwtService jwtService,
                      EmailService emailService, Msg91VerificationService msg91Verification) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.msg91Verification = msg91Verification;
    }

    @Transactional
    public MessageResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        validatePassword(request.password());
        emailService.requireConfigured();
        if (jdbc.queryForObject("SELECT COUNT(*) FROM user_account WHERE email = ?", Integer.class, email) > 0) {
            throw new IllegalArgumentException("An account with that email already exists.");
        }
        Long userId = jdbc.queryForObject("""
                INSERT INTO user_account (login_identifier, email, password_hash, role, email_verified)
                VALUES (?, ?, ?, 'USER', FALSE) RETURNING id
                """, Long.class, email, email, passwordEncoder.encode(request.password()));
        String token = issueToken(userId, "VERIFY_EMAIL", Duration.ofHours(24));
        emailService.sendVerification(email, token);
        return new MessageResponse("We sent a verification link to your email address.");
    }

    @Transactional
    public MessageResponse requestVerification(String rawEmail) {
        emailService.requireConfigured();
        String email = normalizeEmail(rawEmail);
        List<Long> users = jdbc.query("SELECT id FROM user_account WHERE email = ? AND role = 'USER' AND email_verified = FALSE",
                (rs, row) -> rs.getLong("id"), email);
        if (!users.isEmpty()) {
            String token = issueToken(users.get(0), "VERIFY_EMAIL", Duration.ofHours(24));
            emailService.sendVerification(email, token);
        }
        return new MessageResponse("If an unverified account exists for that address, a new link has been sent.");
    }

    @Transactional
    public MessageResponse verifyEmail(String rawToken) {
        UserToken token = findValidToken(rawToken, "VERIFY_EMAIL");
        jdbc.update("UPDATE user_account SET email_verified = TRUE WHERE id = ?", token.userId());
        jdbc.update("DELETE FROM account_email_token WHERE user_id = ? AND purpose = 'VERIFY_EMAIL'", token.userId());
        return new MessageResponse("Your email is verified. You can now sign in.");
    }

    @Transactional
    public MessageResponse requestPasswordReset(String rawEmail) {
        emailService.requireConfigured();
        String email = normalizeEmail(rawEmail);
        List<Long> users = jdbc.query("""
                SELECT id FROM user_account WHERE email = ? AND email_verified = TRUE
                """, (rs, row) -> rs.getLong("id"), email);
        if (!users.isEmpty()) {
            String token = issueToken(users.get(0), "RESET_PASSWORD", Duration.ofMinutes(30));
            emailService.sendPasswordReset(email, token);
        }
        return new MessageResponse("If a verified account exists for that address, a password reset link has been sent.");
    }

    @Transactional
    public MessageResponse resetPassword(String rawToken, String password) {
        validatePassword(password);
        UserToken token = findValidToken(rawToken, "RESET_PASSWORD");
        jdbc.update("UPDATE user_account SET password_hash = ? WHERE id = ?",
                passwordEncoder.encode(password), token.userId());
        jdbc.update("DELETE FROM account_email_token WHERE user_id = ?", token.userId());
        return new MessageResponse("Your password has been updated. You can now sign in.");
    }

    public AuthResponse login(String rawEmail, String password) {
        String email = normalizeEmail(rawEmail);
        var users = jdbc.query("""
                SELECT password_hash, role, email_verified FROM user_account
                WHERE login_identifier = ? AND email IS NOT NULL
                """, (rs, row) -> new LoginRecord(rs.getString("password_hash"),
                rs.getString("role"), rs.getBoolean("email_verified")), email);
        if (users.isEmpty() || password == null || !passwordEncoder.matches(password, users.get(0).passwordHash())) {
            throw new IllegalArgumentException("Email or password is incorrect.");
        }
        if (!users.get(0).emailVerified()) {
            throw new IllegalArgumentException("Verify your email address before signing in.");
        }
        return response(email, email, users.get(0).role());
    }

    public AuthResponse loginWithMsg91Token(String accessToken) {
        VerifiedIdentifier verified = msg91Verification.verify(accessToken);
        List<LoginAccount> accounts = findLoginAccount(verified.loginIdentifier());
        if (accounts.isEmpty()) {
            jdbc.update("""
                    INSERT INTO user_account (login_identifier, email, phone_number, password_hash, role, email_verified)
                    VALUES (?, ?, ?, ?, 'USER', TRUE)
                    ON CONFLICT (login_identifier) DO NOTHING
                    """, verified.loginIdentifier(), verified.email(), verified.phoneNumber(),
                    passwordEncoder.encode(generateToken()));
            accounts = findLoginAccount(verified.loginIdentifier());
        } else if (verified.email() != null) {
            jdbc.update("UPDATE user_account SET email_verified = TRUE WHERE login_identifier = ?",
                    verified.loginIdentifier());
        } else {
            jdbc.update("UPDATE user_account SET phone_number = ?, email_verified = TRUE WHERE login_identifier = ?",
                    verified.phoneNumber(), verified.loginIdentifier());
        }
        if (accounts.isEmpty()) throw new IllegalStateException("Verified MSG91 identity could not be saved.");
        LoginAccount account = accounts.get(0);
        return response(account.loginIdentifier(), account.email(), account.role());
    }

    private List<LoginAccount> findLoginAccount(String loginIdentifier) {
        return jdbc.query("""
                SELECT login_identifier, email, role FROM user_account WHERE login_identifier = ?
                """, (rs, row) -> new LoginAccount(rs.getString("login_identifier"),
                rs.getString("email"), rs.getString("role")), loginIdentifier);
    }

    private String issueToken(long userId, String purpose, Duration timeToLive) {
        jdbc.update("DELETE FROM account_email_token WHERE expires_at < NOW()");
        jdbc.update("DELETE FROM account_email_token WHERE user_id = ? AND purpose = ?", userId, purpose);
        String token = generateToken();
        jdbc.update("""
                INSERT INTO account_email_token (user_id, token_hash, purpose, expires_at)
                VALUES (?, ?, ?, ?)
                """, userId, hashToken(token), purpose, OffsetDateTime.now().plus(timeToLive));
        return token;
    }

    private UserToken findValidToken(String rawToken, String purpose) {
        if (rawToken == null || rawToken.isBlank()) throw new IllegalArgumentException("This link is invalid or has expired.");
        List<UserToken> tokens = jdbc.query("""
                SELECT user_id, expires_at FROM account_email_token
                WHERE token_hash = ? AND purpose = ?
                """, (rs, row) -> new UserToken(rs.getLong("user_id"),
                rs.getObject("expires_at", OffsetDateTime.class)), hashToken(rawToken), purpose);
        if (tokens.isEmpty() || !tokens.get(0).expiresAt().isAfter(OffsetDateTime.now())) {
            throw new IllegalArgumentException("This link is invalid or has expired.");
        }
        return tokens.get(0);
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    private AuthResponse response(String identifier, String email, String role) {
        return new AuthResponse(jwtService.issue(identifier, role), email, role, identifier);
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Use a password with at least 8 characters.");
        }
    }

    private String normalizeEmail(String email) {
        if (email == null || !email.contains("@") || email.length() > 254) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private record UserToken(long userId, OffsetDateTime expiresAt) {}

    private record LoginRecord(String passwordHash, String role, boolean emailVerified) {}

    private record LoginAccount(String loginIdentifier, String email, String role) {}
}
