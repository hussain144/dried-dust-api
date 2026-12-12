package in.drieddust.store;

import in.drieddust.store.ApiModels.CustomerOrder;
import in.drieddust.store.ApiModels.OrderLine;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

class EmailServiceTest {
    @Test
    void orderConfirmationIncludesItemsAndServerCalculatedTotal() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        ObjectProvider<JavaMailSender> provider = providerFor(mailSender);
        EmailService emailService = new EmailService(provider, true, "shop@example.com",
                "smtp.gmail.com", "local-test-secret", "http://localhost:4200");
        CustomerOrder order = new CustomerOrder(24L, "PENDING_PAYMENT", new BigDecimal("598.00"),
                new BigDecimal("49.00"), new BigDecimal("647.00"), OffsetDateTime.now(),
                List.of(new OrderLine(1L, "Amla Powder", 2, new BigDecimal("299.00"))));

        emailService.sendOrderConfirmation("customer@example.com", order);

        ArgumentCaptor<SimpleMailMessage> captured = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captured.capture());
        assertEquals("customer@example.com", captured.getValue().getTo()[0]);
        assertTrue(captured.getValue().getText().contains("Amla Powder x 2"));
        assertTrue(captured.getValue().getText().contains("Total: ₹647.00"));
    }

    @Test
    void refusesToSendWhenSmtpIsDisabled() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailService emailService = new EmailService(providerFor(mailSender), false,
                "shop@example.com", "smtp.gmail.com", "local-test-secret", "http://localhost:4200");

        assertThrows(EmailDeliveryException.class, () -> emailService.sendVerification("customer@example.com", "token"));
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    private ObjectProvider<JavaMailSender> providerFor(JavaMailSender mailSender) {
        StaticListableBeanFactory factory = new StaticListableBeanFactory();
        factory.addBean("mailSender", mailSender);
        return factory.getBeanProvider(JavaMailSender.class);
    }
}
