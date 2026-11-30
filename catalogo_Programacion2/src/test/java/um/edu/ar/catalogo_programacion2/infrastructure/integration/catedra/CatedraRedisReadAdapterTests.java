package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogChanges;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogSyncMetadata;
import um.edu.ar.catalogo_programacion2.application.integration.ChangedCatalogEntities;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatedraRedisReadAdapterTests {

    private static final String CURRENT_VERSION_KEY = "catedra:sync:current-version";
    private static final String OLDEST_VERSION_KEY = "catedra:sync:oldest-available-version";
    private static final String METADATA_KEY = "catedra:sync:metadata";
    private static final String CATEGORY_HASH = "catedra:sync:professional-categories";
    private static final String PROFESSIONAL_HASH = "catedra:sync:professionals";
    private static final String SCHEDULE_HASH = "catedra:sync:weekly-schedules";

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private HashOperations<String, Object, Object> hashOperations;
    private CatedraRedisReadAdapter adapter;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        hashOperations = mock(HashOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        adapter = new CatedraRedisReadAdapter(redisTemplate, new ObjectMapper().findAndRegisterModules());
    }

    @Test
    void readsAndValidatesVersionKeysAgainstMetadataHash() {
        when(valueOperations.get(CURRENT_VERSION_KEY)).thenReturn("7");
        when(valueOperations.get(OLDEST_VERSION_KEY)).thenReturn("4");
        when(hashOperations.entries(METADATA_KEY)).thenReturn(Map.of(
            "currentVersion", "7",
            "oldestAvailableVersion", "4",
            "publishedAt", "2026-09-10T13:44:59Z"
        ));

        CatalogSyncMetadata metadata = adapter.readMetadata();

        assertThat(metadata).isEqualTo(new CatalogSyncMetadata(
            7, 4, Instant.parse("2026-09-10T13:44:59Z")
        ));
        verify(valueOperations).get(CURRENT_VERSION_KEY);
        verify(valueOperations).get(OLDEST_VERSION_KEY);
        verify(hashOperations).entries(METADATA_KEY);
    }

    @Test
    void rejectsInconsistentVersionMetadata() {
        when(valueOperations.get(CURRENT_VERSION_KEY)).thenReturn("8");
        when(valueOperations.get(OLDEST_VERSION_KEY)).thenReturn("4");
        when(hashOperations.entries(METADATA_KEY)).thenReturn(Map.of(
            "currentVersion", "7",
            "oldestAvailableVersion", "4",
            "publishedAt", "2026-09-10T13:44:59Z"
        ));

        assertThatThrownBy(adapter::readMetadata)
            .isInstanceOfSatisfying(CatedraRedisException.class, exception ->
                assertThat(exception.kind()).isEqualTo(CatedraRedisException.Kind.INVALID_DATA)
            );
    }

    @Test
    void readsChangeVersionAndAffectedIds() {
        when(valueOperations.get("catedra:sync:changes:7")).thenReturn("""
            {
              "version": 7,
              "changes": {
                "professionalCategories": [],
                "professionals": [15],
                "weeklySchedules": [21]
              }
            }
            """);

        CatalogChanges changes = adapter.readChanges(7);

        assertThat(changes.version()).isEqualTo(7);
        assertThat(changes.professionalCategoryIds()).isEmpty();
        assertThat(changes.professionalIds()).containsExactly(15L);
        assertThat(changes.weeklyScheduleIds()).containsExactly(21L);
        verify(valueOperations).get("catedra:sync:changes:7");
    }

    @Test
    void readsOnlyAffectedEntityFieldsAndMapsThemToDomain() {
        CatalogChanges changes = new CatalogChanges(7, Set.of(1L), Set.of(15L), Set.of(21L));
        when(hashOperations.get(CATEGORY_HASH, "1")).thenReturn("""
            {"id":1,"name":"Clinica medica","description":"Atencion general","enabled":true,
             "createdAt":"2026-07-01T12:00:00Z","updatedAt":"2026-09-10T13:40:00Z"}
            """);
        when(hashOperations.get(PROFESSIONAL_HASH, "15")).thenReturn("""
            {"id":15,"categoryId":1,"firstName":"Ana","lastName":"Gomez","enabled":true,
             "createdAt":"2026-07-01T12:00:00Z","updatedAt":"2026-09-10T13:40:00Z"}
            """);
        when(hashOperations.get(SCHEDULE_HASH, "21")).thenReturn("""
            {"id":21,"professionalId":15,"dayOfWeek":"MONDAY","startTime":"09:00:00",
             "endTime":"12:00:00","slotDurationMinutes":30,"enabled":true,
             "createdAt":"2026-07-01T12:00:00Z","updatedAt":"2026-09-10T13:40:00Z"}
            """);

        ChangedCatalogEntities entities = adapter.readChangedEntities(changes);

        assertThat(entities.professionalCategories()).containsKey(1L);
        assertThat(entities.professionals().get(15L).categoryId()).isEqualTo(1);
        assertThat(entities.weeklySchedules().get(21L).dayOfWeek()).hasToString("MONDAY");
        verify(hashOperations).get(CATEGORY_HASH, "1");
        verify(hashOperations).get(PROFESSIONAL_HASH, "15");
        verify(hashOperations).get(SCHEDULE_HASH, "21");
    }

    @Test
    void omitsMissingFieldsSoIncrementalCallerCanDetectRemovedEntities() {
        CatalogChanges changes = new CatalogChanges(7, Set.of(1L), Set.of(), Set.of());

        ChangedCatalogEntities entities = adapter.readChangedEntities(changes);

        assertThat(entities.professionalCategories()).isEmpty();
        verify(hashOperations).get(CATEGORY_HASH, "1");
    }

    @Test
    void rejectsEntityWhenItsJsonIdDoesNotMatchTheHashField() {
        CatalogChanges changes = new CatalogChanges(7, Set.of(1L), Set.of(), Set.of());
        when(hashOperations.get(CATEGORY_HASH, "1")).thenReturn("""
            {"id":99,"name":"Clinica","enabled":true,
             "createdAt":"2026-07-01T12:00:00Z","updatedAt":"2026-09-10T13:40:00Z"}
            """);

        assertThatThrownBy(() -> adapter.readChangedEntities(changes))
            .isInstanceOfSatisfying(CatedraRedisException.class, exception ->
                assertThat(exception.kind()).isEqualTo(CatedraRedisException.Kind.INVALID_DATA)
            );
    }

    @Test
    void translatesRedisConnectionFailureWithoutIncludingCredentials() {
        when(valueOperations.get(CURRENT_VERSION_KEY))
            .thenThrow(new RedisConnectionFailureException("connection failed"));

        assertThatThrownBy(adapter::readMetadata)
            .isInstanceOfSatisfying(CatedraRedisException.class, exception -> {
                assertThat(exception.kind()).isEqualTo(CatedraRedisException.Kind.UNAVAILABLE);
                assertThat(exception.getMessage()).doesNotContain("password", "secret");
            });
    }
}
