package com.mystore.model;

import jakarta.persistence.*;

@Entity
@Table(name = "saved_products", uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "product_id"}))
public class SavedProduct {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(name = "account_id", nullable = false)
    public Long accountId;
    @Column(name = "product_id", nullable = false)
    public Long productId;
}
