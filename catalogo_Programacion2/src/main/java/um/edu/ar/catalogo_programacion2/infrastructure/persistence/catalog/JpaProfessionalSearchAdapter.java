package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.catalogo_programacion2.application.catalog.ProfessionalSearchCriteria;
import um.edu.ar.catalogo_programacion2.application.catalog.ProfessionalSearchItem;
import um.edu.ar.catalogo_programacion2.application.catalog.ProfessionalSearchPage;
import um.edu.ar.catalogo_programacion2.application.catalog.ProfessionalSearchPort;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class JpaProfessionalSearchAdapter implements ProfessionalSearchPort {

    private final SpringDataProfessionalRepository professionalRepository;
    private final SpringDataWeeklyScheduleRepository scheduleRepository;

    public JpaProfessionalSearchAdapter(
        SpringDataProfessionalRepository professionalRepository,
        SpringDataWeeklyScheduleRepository scheduleRepository
    ) {
        this.professionalRepository = professionalRepository;
        this.scheduleRepository = scheduleRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ProfessionalSearchPage search(ProfessionalSearchCriteria criteria, int page, int size) {
        Page<ProfessionalJpaEntity> professionals = professionalRepository.search(
            criteria.categoryId(),
            criteria.name() == null ? "" : criteria.name(),
            criteria.enabled(),
            criteria.availableOnDay(),
            PageRequest.of(page, size, Sort.by("lastName").ascending()
                .and(Sort.by("firstName").ascending())
                .and(Sort.by("id").ascending()))
        );

        List<Long> professionalIds = professionals.getContent().stream()
            .map(professional -> professional.toDomain().id())
            .toList();
        Map<Long, List<WeeklySchedule>> schedulesByProfessional = new HashMap<>();
        scheduleRepository.findAllByProfessional_IdInAndEnabledTrueOrderByProfessional_IdAscDayOfWeekAscStartTimeAsc(
            professionalIds
        ).forEach(schedule -> schedulesByProfessional
            .computeIfAbsent(schedule.toDomain().professionalId(), ignored -> new ArrayList<>())
            .add(schedule.toDomain()));

        List<ProfessionalSearchItem> content = professionals.getContent().stream()
            .map(professional -> {
                var domain = professional.toDomain();
                return new ProfessionalSearchItem(
                    domain.id(),
                    domain.categoryId(),
                    professional.categoryName(),
                    domain.firstName(),
                    domain.lastName(),
                    domain.enabled(),
                    schedulesByProfessional.getOrDefault(domain.id(), List.of())
                );
            })
            .toList();

        return new ProfessionalSearchPage(
            content,
            professionals.getNumber(),
            professionals.getSize(),
            professionals.getTotalElements(),
            professionals.getTotalPages()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProfessionalSearchItem> findById(Long professionalId) {
        Optional<ProfessionalJpaEntity> professional = professionalRepository.findById(professionalId);
        if (professional.isEmpty()) {
            return Optional.empty();
        }
        ProfessionalJpaEntity entity = professional.get();
        var domain = entity.toDomain();
        var schedules = scheduleRepository
            .findAllByProfessional_IdInAndEnabledTrueOrderByProfessional_IdAscDayOfWeekAscStartTimeAsc(
                List.of(professionalId)
            )
            .stream()
            .map(schedule -> schedule.toDomain())
            .toList();
        return Optional.of(new ProfessionalSearchItem(
            domain.id(),
            domain.categoryId(),
            entity.categoryName(),
            domain.firstName(),
            domain.lastName(),
            domain.enabled(),
            schedules
        ));
    }
}
