package com.mystore.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchases")
public class Purchase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false)
    public Long accountId;
    public Instant date;
    public long total;
    public String payment;
    // Order history keeps product names and prices at purchase time.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "purchase_items", joinColumns = @JoinColumn(name = "purchase_id"))
    public List<OrderLine> items = new ArrayList<>();
}
