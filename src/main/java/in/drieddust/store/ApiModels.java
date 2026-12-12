package in.drieddust.store;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ApiModels {
    private ApiModels() {}

    public record Product(Long id, String name, String category, String description, BigDecimal price,
                          BigDecimal offerPrice, String weight, String imageUrl, int stock, String badge) {}

    public record ProductRequest(@NotBlank String name, @NotBlank String category, String description,
                                 @NotNull @Positive BigDecimal price, BigDecimal offerPrice,
                                 @NotBlank String weight, @NotBlank String imageUrl, @Min(0) int stock, String badge) {}

    public record AuthRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record RegisterRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record AuthResponse(String token, String email, String role, String identifier) {}

    public record Msg91TokenRequest(@NotBlank @Size(max = 8192) String accessToken) {}

    public record MessageResponse(String message) {}

    public record EmailRequest(@NotBlank @Email String email) {}

    public record EmailTokenRequest(@NotBlank String token) {}

    public record PasswordResetRequest(@NotBlank String token, @NotBlank String password) {}

    public record OrderLineRequest(@NotNull Long productId, @Min(1) int quantity) {}

    public record CreateOrderRequest(@NotNull List<OrderLineRequest> items) {}

    public record OrderLine(Long productId, String productName, int quantity, BigDecimal unitPrice) {}

    public record CustomerOrder(Long id, String status, BigDecimal subtotal, BigDecimal deliveryCharge,
                                BigDecimal total, OffsetDateTime createdAt, List<OrderLine> items) {}

    public record OrderStatusRequest(String status) {}

    public record StoreSettings(@NotNull @Min(0) BigDecimal deliveryCharge,
                                @NotNull @Min(0) BigDecimal freeDeliveryThreshold) {}

    public record ImageResponse(String url) {}
}
