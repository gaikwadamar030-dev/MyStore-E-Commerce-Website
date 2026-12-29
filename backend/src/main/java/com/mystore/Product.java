package com.mystore;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
 public Long id;
 public String name;
 public String category;
 public BigDecimal price;
 public String image;
 public int stock;
}
