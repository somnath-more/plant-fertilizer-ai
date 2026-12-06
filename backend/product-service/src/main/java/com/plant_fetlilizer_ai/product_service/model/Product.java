package com.plant_fetlilizer_ai.product_service.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private Integer stock = 0;

    private String category;

    @Column(name = "created_by_user_id")
    private Long createdBy;

    @Transient
    private String createdByName;

    private String imageUrl;

    @Column(name = "npk_ratio")
    private String npkRatio;

    private String weight;

    private Boolean organic = true;

    private Boolean featured = false;

    private Integer rating = 0;

    private Integer reviewCount = 0;

    @Column(nullable = false)
    private Boolean liked = false;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
