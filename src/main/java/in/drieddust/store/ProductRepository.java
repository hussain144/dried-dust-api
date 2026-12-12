package in.drieddust.store;

import in.drieddust.store.ApiModels.Product;
import in.drieddust.store.ApiModels.ProductRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ProductRepository {
    private static final RowMapper<Product> MAPPER = (rs, row) -> new Product(
            rs.getLong("id"), rs.getString("name"), rs.getString("category"), rs.getString("description"),
            rs.getBigDecimal("price"), rs.getBigDecimal("offer_price"), rs.getString("weight"),
            rs.getString("image_url"), rs.getInt("stock"), rs.getString("badge"));

    private final JdbcTemplate jdbc;

    public ProductRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Product> findAll() {
        return jdbc.query("SELECT * FROM product WHERE active = TRUE ORDER BY id", MAPPER);
    }

    public Optional<Product> findById(long id) {
        return jdbc.query("SELECT * FROM product WHERE id = ? AND active = TRUE", MAPPER, id).stream().findFirst();
    }

    public Product save(ProductRequest request, Long id) {
        if (id == null) {
            Long createdId = jdbc.queryForObject("""
                    INSERT INTO product (name, category, description, price, offer_price, weight, image_url, stock, badge)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                    """, Long.class, request.name().trim(), request.category(), request.description(),
                    request.price(), request.offerPrice(), request.weight(), request.imageUrl(), request.stock(), request.badge());
            return findById(createdId).orElseThrow();
        }
        int updated = jdbc.update("""
                UPDATE product SET name = ?, category = ?, description = ?, price = ?, offer_price = ?,
                    weight = ?, image_url = ?, stock = ?, badge = ? WHERE id = ? AND active = TRUE
                """, request.name().trim(), request.category(), request.description(), request.price(),
                request.offerPrice(), request.weight(), request.imageUrl(), request.stock(), request.badge(), id);
        if (updated == 0) throw new IllegalArgumentException("Product not found.");
        return findById(id).orElseThrow();
    }

    public void delete(long id) {
        if (jdbc.update("UPDATE product SET active = FALSE WHERE id = ? AND active = TRUE", id) == 0) {
            throw new IllegalArgumentException("Product not found.");
        }
    }
}
