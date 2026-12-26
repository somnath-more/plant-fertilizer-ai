package com.plant_fertilizer_ai.blog_service.model;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "articles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 500)
    private String excerpt;

    @Column(length = 10000)
    private String content;

    private String category;
    @Column(name = "published_by_user_id")
    private Long publishedBy;

    @Transient
    private String publishedByName;

    private String imageUrl;

    private String readTime;

    private Boolean published = false;

    private Integer views = 0;

    private Integer likes = 0;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "blog_likes",
            joinColumns = @JoinColumn(name = "blog_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"blog_id", "user_id"}))
    @Column(name = "user_id", nullable = false)
    private Set<Long> likedBy = new HashSet<>();

    private LocalDateTime publishedAt;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
