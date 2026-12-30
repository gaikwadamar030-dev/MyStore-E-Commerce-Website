package com.mystore.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Product {
    @Id
    public Long id;
    public String name;
    public int price;
    public String category;
    public String image;
    public int stock = 10;
    public boolean active = true;
}
