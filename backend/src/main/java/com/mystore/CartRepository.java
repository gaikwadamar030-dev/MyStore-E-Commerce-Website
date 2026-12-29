package com.mystore;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CartRepository extends JpaRepository<CartItem,Long> {
 List<CartItem> findByCustomerId(Long customerId);
 Optional<CartItem> findByCustomerIdAndProductId(Long customerId,Long productId);
}
