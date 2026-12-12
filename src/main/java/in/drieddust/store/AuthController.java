package in.drieddust.store;

import in.drieddust.store.ApiModels.AuthRequest;
import in.drieddust.store.ApiModels.AuthResponse;
import in.drieddust.store.ApiModels.EmailRequest;
import in.drieddust.store.ApiModels.EmailTokenRequest;
import in.drieddust.store.ApiModels.MessageResponse;
import in.drieddust.store.ApiModels.Msg91TokenRequest;
import in.drieddust.store.ApiModels.PasswordResetRequest;
import in.drieddust.store.ApiModels.RegisterRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public MessageResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest request) {
        return auth.login(request.email(), request.password());
    }

    @PostMapping("/msg91/verify")
    public AuthResponse verifyMsg91Token(@Valid @RequestBody Msg91TokenRequest request) {
        return auth.loginWithMsg91Token(request.accessToken());
    }

    @PostMapping("/verification/request")
    public MessageResponse requestVerification(@Valid @RequestBody EmailRequest request) {
        return auth.requestVerification(request.email());
    }

    @PostMapping("/verify-email")
    public MessageResponse verifyEmail(@Valid @RequestBody EmailTokenRequest request) {
        return auth.verifyEmail(request.token());
    }

    @PostMapping("/password-reset/request")
    public MessageResponse requestPasswordReset(@Valid @RequestBody EmailRequest request) {
        return auth.requestPasswordReset(request.email());
    }

    @PostMapping("/password-reset/confirm")
    public MessageResponse resetPassword(@Valid @RequestBody PasswordResetRequest request) {
        return auth.resetPassword(request.token(), request.password());
    }
}
