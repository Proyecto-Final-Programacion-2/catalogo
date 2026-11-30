package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogChanges;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogHistoryUnavailableException;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogSyncMetadata;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraSyncReadPort;
import um.edu.ar.catalogo_programacion2.application.integration.ChangedCatalogEntities;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.Professional;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.ProfessionalCategory;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToLongFunction;

@Component
@ConditionalOnExpression("'${app.catedra.redis.host:}' != ''")
public class CatedraRedisReadAdapter implements CatedraSyncReadPort {

    private static final String CURRENT_VERSION_KEY = "catedra:sync:current-version";
    private static final String OLDEST_VERSION_KEY = "catedra:sync:oldest-available-version";
    private static final String METADATA_KEY = "catedra:sync:metadata";
    private static final String CATEGORY_HASH = "catedra:sync:professional-categories";
    private static final String PROFESSIONAL_HASH = "catedra:sync:professionals";
    private static final String SCHEDULE_HASH = "catedra:sync:weekly-schedules";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public CatedraRedisReadAdapter(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public CatalogSyncMetadata readMetadata() {
        try {
            Map<Object, Object> metadata = hashOperations().entries(METADATA_KEY);
            long currentVersion = parseVersion(
                valueOperations().get(CURRENT_VERSION_KEY),
                CURRENT_VERSION_KEY
            );
            long oldestVersion = parseVersion(
                valueOperations().get(OLDEST_VERSION_KEY),
                OLDEST_VERSION_KEY
            );
            long metadataCurrentVersion = parseVersion(metadata.get("currentVersion"), "metadata.currentVersion");
            long metadataOldestVersion = parseVersion(
                metadata.get("oldestAvailableVersion"),
                "metadata.oldestAvailableVersion"
            );
            if (currentVersion != metadataCurrentVersion || oldestVersion != metadataOldestVersion) {
                throw invalidData("Redis version keys and metadata are inconsistent.");
            }
            return new CatalogSyncMetadata(
                currentVersion,
                oldestVersion,
                Instant.parse(requiredString(metadata.get("publishedAt"), "metadata.publishedAt"))
            );
        } catch (DataAccessException exception) {
            throw unavailable(exception);
        } catch (IllegalArgumentException exception) {
            throw new CatedraRedisException(
                CatedraRedisException.Kind.INVALID_DATA,
                "Redis synchronization metadata is invalid."
            );
        }
    }

    @Override
    public CatalogChanges readChanges(long version) {
        if (version < 1) {
            throw new IllegalArgumentException("Change version must be positive.");
        }
        try {
            String json = valueOperations().get("catedra:sync:changes:" + version);
            if (json == null) {
                throw new CatalogHistoryUnavailableException(
                    "Redis change record is unavailable for version " + version + "."
                );
            }
            ChangeResponse response = objectMapper.readValue(json, ChangeResponse.class);
            if (response.version() != version) {
                throw invalidData("Redis change record version does not match its key.");
            }
            return new CatalogChanges(
                response.version(),
                response.changes().professionalCategories(),
                response.changes().professionals(),
                response.changes().weeklySchedules()
            );
        } catch (DataAccessException exception) {
            throw unavailable(exception            );
        } catch (JsonProcessingException | NullPointerException | IllegalArgumentException exception) {
            throw new CatedraRedisException(
                CatedraRedisException.Kind.INVALID_DATA,
                "Redis change record is invalid for version " + version + "."
            );
        }
    }

    @Override
    public ChangedCatalogEntities readChangedEntities(CatalogChanges changes) {
        try {
            return new ChangedCatalogEntities(
                mapHashEntities(CATEGORY_HASH, changes.professionalCategoryIds(),
                    CategoryResponse.class, CategoryResponse::id, this::toDomain),
                mapHashEntities(PROFESSIONAL_HASH, changes.professionalIds(),
                    ProfessionalResponse.class, ProfessionalResponse::id, this::toDomain),
                mapHashEntities(SCHEDULE_HASH, changes.weeklyScheduleIds(),
                    ScheduleResponse.class, ScheduleResponse::id, this::toDomain)
            );
        } catch (DataAccessException exception) {
            throw unavailable(exception);
        }
    }

    private <T, D> Map<Long, D> mapHashEntities(
        String key,
        Set<Long> ids,
        Class<T> responseType,
        ToLongFunction<T> idExtractor,
        Function<T, D> mapper
    ) {
        Map<Long, T> responses = readHashEntities(key, ids, responseType, idExtractor);
        Map<Long, D> entities = new HashMap<>();
        responses.forEach((id, response) -> entities.put(id, mapper.apply(response)));
        return entities;
    }

    private <T> Map<Long, T> readHashEntities(
        String key,
        Set<Long> ids,
        Class<T> type,
        ToLongFunction<T> idExtractor
    ) {
        Map<Long, T> entities = new HashMap<>();
        for (Long id : ids) {
            Object value = hashOperations().get(key, id.toString());
            // Missing fields are omitted: incremental synchronization can interpret this as a physical deletion.
            if (value != null) {
                try {
                    T entity = objectMapper.readValue(value.toString(), type);
                    if (idExtractor.applyAsLong(entity) != id) {
                        throw invalidData("Redis entity ID does not match its Hash field.");
                    }
                    entities.put(id, entity);
                } catch (JsonProcessingException | RuntimeException exception) {
                    if (exception instanceof CatedraRedisException redisException) {
                        throw redisException;
                    }
                    throw new CatedraRedisException(
                        CatedraRedisException.Kind.INVALID_DATA,
                        "Redis entity data is invalid in " + key + " for ID " + id + ".",
                        exception
                    );
                }
            }
        }
        return entities;
    }

    private ProfessionalCategory toDomain(CategoryResponse response) {
        return new ProfessionalCategory(
            response.id(),
            response.name(),
            response.description(),
            response.enabled(),
            response.createdAt(),
            response.updatedAt()
        );
    }

    private Professional toDomain(ProfessionalResponse response) {
        return new Professional(
            response.id(),
            response.categoryId(),
            response.firstName(),
            response.lastName(),
            response.enabled(),
            response.createdAt(),
            response.updatedAt()
        );
    }

    private WeeklySchedule toDomain(ScheduleResponse response) {
        return new WeeklySchedule(
            response.id(),
            response.professionalId(),
            response.dayOfWeek(),
            response.startTime(),
            response.endTime(),
            response.slotDurationMinutes(),
            response.enabled(),
            response.createdAt(),
            response.updatedAt()
        );
    }

    private long parseVersion(Object value, String source) {
        String text = requiredString(value, source);
        try {
            long version = Long.parseLong(text);
            if (version < 0) {
                throw new NumberFormatException("negative");
            }
            return version;
        } catch (NumberFormatException exception) {
            throw invalidData(source + " must contain a non-negative decimal version.");
        }
    }

    private String requiredString(Object value, String source) {
        if (value == null || value.toString().isBlank()) {
            throw new CatedraRedisException(
                CatedraRedisException.Kind.MISSING_DATA,
                "Required Redis data is missing: " + source + "."
            );
        }
        return value.toString();
    }

    private ValueOperations<String, String> valueOperations() {
        return redisTemplate.opsForValue();
    }

    private HashOperations<String, Object, Object> hashOperations() {
        return redisTemplate.opsForHash();
    }

    private CatedraRedisException unavailable(DataAccessException cause) {
        return new CatedraRedisException(
            CatedraRedisException.Kind.UNAVAILABLE,
            "The catedra Redis service could not be reached.",
            cause
        );
    }

    private CatedraRedisException invalidData(String message) {
        return new CatedraRedisException(CatedraRedisException.Kind.INVALID_DATA, message);
    }

    private record ChangeResponse(long version, Changes changes) {
    }

    private record Changes(Set<Long> professionalCategories, Set<Long> professionals, Set<Long> weeklySchedules) {
    }

    private record CategoryResponse(
        Long id,
        String name,
        String description,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
    ) {
    }

    private record ProfessionalResponse(
        Long id,
        Long categoryId,
        String firstName,
        String lastName,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
    ) {
    }

    private record ScheduleResponse(
        Long id,
        Long professionalId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        int slotDurationMinutes,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
    ) {
    }
}
