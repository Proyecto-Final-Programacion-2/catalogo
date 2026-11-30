package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;

/**
 * Adaptador JPA de la agenda. El día se guarda como texto para conservar el contrato legible.
 */
@Entity
@Table(name = "weekly_schedule")
public class WeeklyScheduleJpaEntity {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professional_id", nullable = false)
    private ProfessionalJpaEntity professional;

    @Column(name = "professional_id", insertable = false, updatable = false)
    private Long professionalId;

    // Evita persistir ordinales numéricos que podrían cambiar al reordenar el enum.
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "slot_duration_minutes", nullable = false)
    private int slotDurationMinutes;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WeeklyScheduleJpaEntity() {
    }

    WeeklyScheduleJpaEntity(WeeklySchedule schedule, ProfessionalJpaEntity professional) {
        this.id = schedule.id();
        this.professional = professional;
        this.dayOfWeek = schedule.dayOfWeek();
        this.startTime = schedule.startTime();
        this.endTime = schedule.endTime();
        this.slotDurationMinutes = schedule.slotDurationMinutes();
        this.enabled = schedule.enabled();
        this.createdAt = schedule.createdAt();
        this.updatedAt = schedule.updatedAt();
    }

    WeeklySchedule toDomain() {
        return new WeeklySchedule(
            id,
            professionalId != null ? professionalId : professional.toDomain().id(),
            dayOfWeek,
            startTime,
            endTime,
            slotDurationMinutes,
            enabled,
            createdAt,
            updatedAt
        );
    }
}
