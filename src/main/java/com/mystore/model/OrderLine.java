package com.mystore.model;

import jakarta.persistence.Embeddable;

@Embeddable
public class OrderLine {
    public Long productId;
    public String name;
    public int quantity;
    public int price;
}
