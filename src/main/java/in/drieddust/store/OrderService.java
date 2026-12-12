package in.drieddust.store;

import in.drieddust.store.ApiModels.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {
    private final JdbcTemplate jdbc;
    private final ProductRepository products;
    private final StoreSettingsService settings;
    private final ApplicationEventPublisher events;

    public OrderService(JdbcTemplate jdbc, ProductRepository products, StoreSettingsService settings,
                        ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.products = products;
        this.settings = settings;
        this.events = events;
    }

    @Transactional
    public CustomerOrder create(String loginIdentifier, CreateOrderRequest request) {
        if (request.items() == null || request.items().isEmpty()) throw new IllegalArgumentException("Your bag is empty.");
        List<OrderLine> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderLineRequest line : request.items()) {
            if (line.quantity() < 1 || line.quantity() > 99) throw new IllegalArgumentException("Choose a valid item quantity.");
            Product product = products.findById(line.productId())
                    .orElseThrow(() -> new IllegalArgumentException("A product in your bag is no longer available."));
            if (product.stock() < line.quantity()) throw new IllegalArgumentException(product.name() + " does not have enough stock.");
            BigDecimal price = product.offerPrice() != null && product.offerPrice().compareTo(product.price()) < 0
                    ? product.offerPrice() : product.price();
            if (jdbc.update("UPDATE product SET stock = stock - ? WHERE id = ? AND stock >= ?",
                    line.quantity(), product.id(), line.quantity()) == 0) {
                throw new IllegalArgumentException(product.name() + " does not have enough stock.");
            }
            subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(line.quantity())));
            items.add(new OrderLine(product.id(), product.name(), line.quantity(), price));
        }
        StoreSettings currentSettings = settings.get();
        BigDecimal delivery = subtotal.compareTo(currentSettings.freeDeliveryThreshold()) >= 0
                ? BigDecimal.ZERO : currentSettings.deliveryCharge();
        List<String> emails = jdbc.query("SELECT email FROM user_account WHERE login_identifier = ?",
                (rs, row) -> rs.getString("email"), loginIdentifier);
        if (emails.isEmpty()) throw new IllegalArgumentException("Sign in again before placing this order.");
        String customerEmail = emails.get(0);
        Long orderId = jdbc.queryForObject("""
                INSERT INTO customer_order (customer_identifier, customer_email, subtotal, delivery_charge, total)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """, Long.class, loginIdentifier, customerEmail, subtotal, delivery, subtotal.add(delivery));
        for (OrderLine item : items) {
            jdbc.update("""
                    INSERT INTO order_item (order_id, product_id, product_name, quantity, unit_price)
                    VALUES (?, ?, ?, ?, ?)
                    """, orderId, item.productId(), item.productName(), item.quantity(), item.unitPrice());
        }
        CustomerOrder order = findById(orderId);
        events.publishEvent(new OrderCreatedEvent(customerEmail, order));
        return order;
    }

    public List<CustomerOrder> findMine(String loginIdentifier) {
        List<Long> ids = jdbc.queryForList("SELECT id FROM customer_order WHERE customer_identifier = ? ORDER BY created_at DESC",
                Long.class, loginIdentifier);
        return ids.stream().map(this::findById).toList();
    }

    public List<CustomerOrder> findAll() {
        List<Long> ids = jdbc.queryForList("SELECT id FROM customer_order ORDER BY created_at DESC", Long.class);
        return ids.stream().map(this::findById).toList();
    }

    @Transactional
    public CustomerOrder updateStatus(long id, String status) {
        List<String> allowed = List.of("PENDING_PAYMENT", "CONFIRMED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED");
        if (!allowed.contains(status)) throw new IllegalArgumentException("Choose a valid order status.");
        List<String> emails = jdbc.query("SELECT customer_email FROM customer_order WHERE id = ?",
                (rs, row) -> rs.getString("customer_email"), id);
        if (emails.isEmpty()) throw new IllegalArgumentException("Order not found.");
        String oldStatus = jdbc.queryForObject("SELECT status FROM customer_order WHERE id = ?", String.class, id);
        if (jdbc.update("UPDATE customer_order SET status = ? WHERE id = ?", status, id) == 0) {
            throw new IllegalArgumentException("Order not found.");
        }
        CustomerOrder order = findById(id);
        if (!status.equals(oldStatus)) events.publishEvent(new OrderStatusChangedEvent(emails.get(0), order));
        return order;
    }

    private CustomerOrder findById(long id) {
        CustomerOrder order = jdbc.queryForObject("""
                SELECT id, status, subtotal, delivery_charge, total, created_at
                FROM customer_order WHERE id = ?
                """, (rs, row) -> new CustomerOrder(rs.getLong("id"), rs.getString("status"),
                rs.getBigDecimal("subtotal"), rs.getBigDecimal("delivery_charge"), rs.getBigDecimal("total"),
                rs.getObject("created_at", OffsetDateTime.class), List.of()), id);
        List<OrderLine> items = jdbc.query("""
                SELECT product_id, product_name, quantity, unit_price FROM order_item WHERE order_id = ? ORDER BY id
                """, (rs, row) -> new OrderLine(rs.getLong("product_id"), rs.getString("product_name"),
                rs.getInt("quantity"), rs.getBigDecimal("unit_price")), id);
        return new CustomerOrder(order.id(), order.status(), order.subtotal(), order.deliveryCharge(),
                order.total(), order.createdAt(), items);
    }
}
