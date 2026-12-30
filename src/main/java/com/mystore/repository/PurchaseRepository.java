package com.mystore.repository;
import com.mystore.model.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    List<Purchase> findByAccountIdOrderByIdDesc(Long accountId);
}
