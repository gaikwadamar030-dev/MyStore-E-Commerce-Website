package com.mystore.controller;

import com.mystore.model.Product;
import com.mystore.repository.ProductRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin/products")
public class AdminController {
    private final ProductRepository products;
    public AdminController(ProductRepository products) { this.products = products; }

    public record ProductInput(@NotBlank @Size(max=120) String name,
        @NotNull @Min(1) @Max(10000000) Integer price,
        @NotBlank @Pattern(regexp="Mobiles|Laptops|Electronics|Footwear|Clothing") String category,
        @NotNull @Size(max=120) String image,
        @NotNull @Min(0) @Max(100000) Integer stock,
        @NotNull Boolean active) {}

    @GetMapping
    public List<Product> all() { return products.findAll(Sort.by("id")); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public synchronized Product add(@Valid @RequestBody ProductInput input) {
        Product product = new Product();
        product.id = products.highestId() + 1;
        apply(product, input);
        return products.saveAndFlush(product);
    }

    @PutMapping("/{id}")
    @Transactional
    public Product edit(@PathVariable Long id, @Valid @RequestBody ProductInput input) {
        Product product = lock(id);
        apply(product, input);
        return products.save(product);
    }

    @DeleteMapping("/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@PathVariable Long id) {
        Product product = lock(id);
        product.active = false;
        products.save(product);
    }

    private Product lock(Long id) {
        return products.lockById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void apply(Product p, ProductInput input) {
        // Only existing, bundled image filenames; no external or executable URLs.
        String image = input.image().trim();
        if (!image.isEmpty() && (!image.matches("[A-Za-z0-9 _.()-]+\\.(jpg|jpeg|png|webp|avif)")
            || !new ClassPathResource("static/" + image).exists())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an existing image filename");
        }
        p.name = input.name().trim();
        p.price = input.price();
        p.category = input.category();
        p.image = image;
        p.stock = input.stock();
        p.active = input.active();
    }
}
