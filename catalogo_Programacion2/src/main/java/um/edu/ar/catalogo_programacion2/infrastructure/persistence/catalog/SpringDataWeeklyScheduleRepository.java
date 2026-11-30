package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SpringDataWeeklyScheduleRepository extends JpaRepository<WeeklyScheduleJpaEntity, Long> {

    List<WeeklyScheduleJpaEntity> findAllByProfessional_IdInAndEnabledTrueOrderByProfessional_IdAscDayOfWeekAscStartTimeAsc(
        Collection<Long> professionalIds
    );
}
