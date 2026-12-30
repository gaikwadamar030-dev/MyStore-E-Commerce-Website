package com.mystore.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mystore.model.Product;
import com.mystore.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import java.io.InputStream;

@Component
public class ProductSeed implements CommandLineRunner {
    private final ProductRepository products;
    private final ObjectMapper mapper;

    public ProductSeed(ProductRepository products, ObjectMapper mapper) {
        this.products = products;
        this.mapper = mapper;
    }

    @Override
    public void run(String... args) throws Exception {
        try (InputStream file = new ClassPathResource("products.json").getInputStream()) {
            Product[] catalog = mapper.readValue(file, Product[].class);
            for (Product product : catalog) {
                if (!products.existsById(product.id)) products.save(product);
            }
        }
    }
}
