package in.drieddust.store;

import in.drieddust.store.ApiModels.Product;
import in.drieddust.store.ApiModels.ProductRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public List<Product> findAll() {
        return products.findAll();
    }

    public Product create(ProductRequest request) {
        validateOfferPrice(request);
        return products.save(request, null);
    }

    public Product update(long id, ProductRequest request) {
        validateOfferPrice(request);
        return products.save(request, id);
    }

    public void delete(long id) {
        products.delete(id);
    }

    private void validateOfferPrice(ProductRequest request) {
        if (request.offerPrice() != null && (request.offerPrice().compareTo(BigDecimal.ZERO) <= 0
                || request.offerPrice().compareTo(request.price()) >= 0)) {
            throw new IllegalArgumentException("Offer price must be greater than zero and lower than the regular price.");
        }
    }
}
