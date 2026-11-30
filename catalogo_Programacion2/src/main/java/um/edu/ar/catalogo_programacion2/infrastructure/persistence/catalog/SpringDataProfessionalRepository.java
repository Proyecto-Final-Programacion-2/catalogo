package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;

public interface SpringDataProfessionalRepository extends JpaRepository<ProfessionalJpaEntity, Long> {

    @EntityGraph(attributePaths = "category")
    @Query(
        value = """
            select p from ProfessionalJpaEntity p
            where (:categoryId is null or p.categoryId = :categoryId)
              and (:name is null
                   or locate(:name, lower(p.firstName)) > 0
                   or locate(:name, lower(p.lastName)) > 0
                   or locate(:name, lower(concat(p.firstName, concat(' ', p.lastName)))) > 0)
              and (:enabled is null or p.enabled = :enabled)
              and (:availableDay is null or exists (
                   select s.id from WeeklyScheduleJpaEntity s
                   where s.professional = p and s.enabled = true and s.dayOfWeek = :availableDay
              ))
            """,
        countQuery = """
            select count(p) from ProfessionalJpaEntity p
            where (:categoryId is null or p.categoryId = :categoryId)
              and (:name is null
                   or locate(:name, lower(p.firstName)) > 0
                   or locate(:name, lower(p.lastName)) > 0
                   or locate(:name, lower(concat(p.firstName, concat(' ', p.lastName)))) > 0)
              and (:enabled is null or p.enabled = :enabled)
              and (:availableDay is null or exists (
                   select s.id from WeeklyScheduleJpaEntity s
                   where s.professional = p and s.enabled = true and s.dayOfWeek = :availableDay
              ))
            """
    )
    Page<ProfessionalJpaEntity> search(
        @Param("categoryId") Long categoryId,
        @Param("name") String name,
        @Param("enabled") Boolean enabled,
        @Param("availableDay") DayOfWeek availableDay,
        Pageable pageable
    );
}
