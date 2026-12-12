package in.drieddust.store;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderEmailListener {
    private static final Logger logger = LoggerFactory.getLogger(OrderEmailListener.class);
    private final EmailService emailService;

    public OrderEmailListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCreated(OrderCreatedEvent event) {
        send(event.order().id(), event.email(), event.order(), true);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        send(event.order().id(), event.email(), event.order(), false);
    }

    private void send(long orderId, String email, in.drieddust.store.ApiModels.CustomerOrder order, boolean confirmation) {
        if (email == null || email.isBlank()) {
            logger.warn("Email notification skipped for order {} because this account has no email address.", orderId);
            return;
        }
        if (!emailService.isEnabled()) {
            logger.warn("Email notification skipped for order {} because SMTP is disabled.", orderId);
            return;
        }
        try {
            if (confirmation) emailService.sendOrderConfirmation(email, order);
            else emailService.sendOrderStatus(email, order);
        } catch (EmailDeliveryException exception) {
            logger.error("Could not send email notification for order {}.", orderId, exception);
        }
    }
}
