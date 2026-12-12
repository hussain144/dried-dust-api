package in.drieddust.store;

import in.drieddust.store.ApiModels.CreateOrderRequest;
import in.drieddust.store.ApiModels.CustomerOrder;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerOrder create(@Valid @RequestBody CreateOrderRequest request, Authentication authentication) {
        return orders.create(authentication.getName(), request);
    }

    @GetMapping("/mine")
    public List<CustomerOrder> mine(Authentication authentication) {
        return orders.findMine(authentication.getName());
    }
}
