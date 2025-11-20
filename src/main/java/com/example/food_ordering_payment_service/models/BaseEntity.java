package com.example.food_ordering_payment_service.models;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;


import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@MappedSuperclass
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SuperBuilder
public abstract class   BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "public_id", length = 36, unique = true, nullable = false, updatable = false)
    @EqualsAndHashCode.Include
    private UUID publicId;

    @CreatedDate
    @Column(name = "creation_date", updatable = false)
    private Instant creationDate;

    @Column(name = "modification_date")
    private Instant modificationDate;

    @Column(nullable = false)
    private Boolean deleted = false;

    @PrePersist
    void onCreate(){
        deleted = false;
        publicId = UUID.randomUUID();
    }

    @PreUpdate
    protected void onUpdate() {
        modificationDate = Instant.now();
    }
}
