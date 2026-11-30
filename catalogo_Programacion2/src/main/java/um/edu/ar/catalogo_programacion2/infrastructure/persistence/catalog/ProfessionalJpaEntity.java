package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.Professional;

import java.time.Instant;

/**
 * Adaptador JPA que representa la relación persistente entre profesional y categoría.
 */
@Entity
@Table(name = "professional")
public class ProfessionalJpaEntity {

    @Id
    private Long id;

    // La asociación es lazy para no cargar la categoría al consultar un profesional.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ProfessionalCategoryJpaEntity category;

    @Column(name = "category_id", insertable = false, updatable = false)
    private Long categoryId;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProfessionalJpaEntity() {
    }

    ProfessionalJpaEntity(Professional professional, ProfessionalCategoryJpaEntity category) {
        this.id = professional.id();
        this.category = category;
        this.firstName = professional.firstName();
        this.lastName = professional.lastName();
        this.enabled = professional.enabled();
        this.createdAt = professional.createdAt();
        this.updatedAt = professional.updatedAt();
    }

    Professional toDomain() {
        // El dominio recibe el ID de la categoría, no una referencia de infraestructura.
        return new Professional(
            id,
            categoryId != null ? categoryId : category.toDomain().id(),
            firstName,
            lastName,
            enabled,
            createdAt,
            updatedAt
        );
    }

    String categoryName() {
        return category.toDomain().name();
    }

}
