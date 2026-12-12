package in.drieddust.store;

import in.drieddust.store.ApiModels.CustomerOrder;
import in.drieddust.store.ApiModels.OrderStatusRequest;
import in.drieddust.store.ApiModels.StoreSettings;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final OrderService orders;
    private final StoreSettingsService settings;

    public AdminController(OrderService orders, StoreSettingsService settings) {
        this.orders = orders;
        this.settings = settings;
    }

    @GetMapping("/orders")
    public List<CustomerOrder> listOrders() {
        return orders.findAll();
    }

    @PatchMapping("/orders/{id}/status")
    public CustomerOrder updateOrder(@PathVariable long id, @RequestBody OrderStatusRequest request) {
        return orders.updateStatus(id, request.status());
    }

    @PutMapping("/settings")
    public StoreSettings updateSettings(@Valid @RequestBody StoreSettings request) {
        return settings.update(request);
    }
}
