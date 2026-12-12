package in.drieddust.store;

import in.drieddust.store.ApiModels.Product;
import in.drieddust.store.ApiModels.ProductRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock ProductRepository products;

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(products);
    }

    @Test
    void createDelegatesValidProductsToTheRepository() {
        ProductRequest request = request("90.00");
        Product product = new Product(1L, request.name(), request.category(), request.description(),
                request.price(), request.offerPrice(), request.weight(), request.imageUrl(), request.stock(), request.badge());
        when(products.save(request, null)).thenReturn(product);

        assertEquals(product, service.create(request));
        verify(products).save(request, null);
    }

    @Test
    void rejectsInvalidOfferPricesBeforeRepositoryAccess() {
        assertThrows(IllegalArgumentException.class, () -> service.create(request("100.00")));
        assertThrows(IllegalArgumentException.class, () -> service.update(1L, request("0.00")));
        verifyNoInteractions(products);
    }

    private ProductRequest request(String offerPrice) {
        return new ProductRequest("Amla Powder", "Fruit", "Description",
                new BigDecimal("100.00"), new BigDecimal(offerPrice), "100 g", "/image.png", 5, null);
    }
}
