package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.ProfessionalCategory;

import java.time.Instant;

/**
 * Adaptador JPA: traduce la categoría de dominio a la tabla relacional y viceversa.
 */
@Entity
@Table(name = "professional_category")
public class ProfessionalCategoryJpaEntity {

    @Id
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 4000)
    private String description;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProfessionalCategoryJpaEntity() {
    }

    // El ID viene del catálogo de la cátedra; esta copia no genera uno nuevo.
    ProfessionalCategoryJpaEntity(ProfessionalCategory category) {
        this.id = category.id();
        this.name = category.name();
        this.description = category.description();
        this.enabled = category.enabled();
        this.createdAt = category.createdAt();
        this.updatedAt = category.updatedAt();
    }

    ProfessionalCategory toDomain() {
        return new ProfessionalCategory(id, name, description, enabled, createdAt, updatedAt);
    }

    Long getId() {
        return id;
    }
}
