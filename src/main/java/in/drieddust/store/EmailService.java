package in.drieddust.store;

import in.drieddust.store.ApiModels.CustomerOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@Service
public class EmailService {
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final boolean enabled;
    private final String senderAddress;
    private final String smtpHost;
    private final String smtpPassword;
    private final String frontendUrl;

    public EmailService(ObjectProvider<JavaMailSender> mailSenders,
                        @Value("${app.mail.enabled:false}") boolean enabled,
                        @Value("${spring.mail.username:}") String senderAddress,
                        @Value("${spring.mail.host:}") String smtpHost,
                        @Value("${spring.mail.password:}") String smtpPassword,
                        @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSenders = mailSenders;
        this.enabled = enabled;
        this.senderAddress = senderAddress;
        this.smtpHost = smtpHost;
        this.smtpPassword = smtpPassword;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void requireConfigured() {
        if (!enabled || senderAddress.isBlank() || smtpHost.isBlank() || smtpPassword.isBlank()) {
            throw new EmailDeliveryException("Email delivery is not configured. Set SMTP settings and MAIL_ENABLED=true.");
        }
    }

    public void sendVerification(String email, String token) {
        send(email, "Verify your Dried Dust account",
                "Welcome to Dried Dust.\n\nVerify your email address using this link:\n"
                        + frontendUrl + "/?verifyEmail=" + encode(token)
                        + "\n\nThis link expires in 24 hours. If you did not create an account, you can ignore this message.");
    }

    public void sendPasswordReset(String email, String token) {
        send(email, "Reset your Dried Dust password",
                "A password reset was requested for your Dried Dust account.\n\nChoose a new password using this link:\n"
                        + frontendUrl + "/?resetToken=" + encode(token)
                        + "\n\nThis link expires in 30 minutes. If you did not request a reset, you can ignore this message.");
    }

    public void sendOrderConfirmation(String email, CustomerOrder order) {
        String items = order.items().stream()
                .map(item -> item.productName() + " x " + item.quantity() + " — ₹"
                        + item.unitPrice().multiply(java.math.BigDecimal.valueOf(item.quantity())))
                .collect(Collectors.joining("\n"));
        send(email, "Dried Dust order #" + order.id() + " received",
                "Thank you for your order.\n\n" + items + "\n\nDelivery: ₹" + order.deliveryCharge()
                        + "\nTotal: ₹" + order.total()
                        + "\n\nYour order is saved. We will confirm payment with you on WhatsApp.");
    }

    public void sendOrderStatus(String email, CustomerOrder order) {
        send(email, "Dried Dust order #" + order.id() + " update",
                "Your order status is now: " + order.status().replace('_', ' ') + ".\n\n"
                        + "You can view your order history by signing in at " + frontendUrl + ".");
    }

    private void send(String recipient, String subject, String body) {
        requireConfigured();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderAddress);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        try {
            JavaMailSender mailSender = mailSenders.getIfAvailable();
            if (mailSender == null) throw new EmailDeliveryException("Email delivery is not configured.");
            mailSender.send(message);
        } catch (EmailDeliveryException exception) {
            throw exception;
        } catch (MailException exception) {
            throw new EmailDeliveryException("Email could not be sent. Check the SMTP configuration.", exception);
        }
    }

    private String encode(String token) {
        return URLEncoder.encode(token, StandardCharsets.UTF_8);
    }
}
