package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraCatalogPort;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraOccupancies;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraOccupancy;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraSnapshot;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.Professional;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.ProfessionalCategory;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.net.URI;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

@Component
public class CatedraRestClientAdapter implements CatedraCatalogPort {

    private static final String SNAPSHOT_PATH = "/api/synchronization/snapshot";
    private static final String OCCUPANCIES_PATH = "/api/appointment-occupancies";

    private final RestClient restClient;
    private final CatedraRestProperties properties;

    public CatedraRestClientAdapter(RestClient catedraRestClient, CatedraRestProperties properties) {
        this.restClient = catedraRestClient;
        this.properties = properties;
    }

    @Override
    public CatedraSnapshot fetchSnapshot() {
        SnapshotResponse response = execute(() -> restClient.get()
            .uri(endpoint(SNAPSHOT_PATH))
            .header(HttpHeaders.AUTHORIZATION, authorizationHeader())
            .retrieve()
            .body(SnapshotResponse.class));

        if (response == null) {
            throw invalidResponse();
        }
        try {
            return new CatedraSnapshot(
                Objects.requireNonNull(response.snapshotVersion(), "snapshotVersion"),
                Objects.requireNonNull(response.generatedAt(), "generatedAt"),
                response.professionalCategories().stream()
                    .map(category -> new ProfessionalCategory(
                        category.id(),
                        category.name(),
                        category.description(),
                        category.enabled(),
                        category.createdAt(),
                        category.updatedAt()
                    ))
                    .toList(),
                response.professionals().stream()
                    .map(professional -> new Professional(
                        professional.id(),
                        professional.categoryId(),
                        professional.firstName(),
                        professional.lastName(),
                        professional.enabled(),
                        professional.createdAt(),
                        professional.updatedAt()
                    ))
                    .toList(),
                response.weeklySchedules().stream()
                    .map(schedule -> new WeeklySchedule(
                        schedule.id(),
                        schedule.professionalId(),
                        schedule.dayOfWeek(),
                        schedule.startTime(),
                        schedule.endTime(),
                        schedule.slotDurationMinutes(),
                        schedule.enabled(),
                        schedule.createdAt(),
                        schedule.updatedAt()
                    ))
                    .toList()
            );
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new CatedraIntegrationException(
                CatedraIntegrationException.Kind.INVALID_RESPONSE,
                "The catedra snapshot response contains invalid or missing fields."
            );
        }
    }

    @Override
    public CatedraOccupancies fetchOccupancies(long professionalId, LocalDate from, LocalDate to) {
        if (professionalId < 1 || from == null || to == null || to.isBefore(from)) {
            throw new IllegalArgumentException("A valid professional and date range are required.");
        }
        OccupanciesResponse response = execute(() -> restClient.get()
            .uri(endpoint(OCCUPANCIES_PATH, professionalId, from, to))
            .header(HttpHeaders.AUTHORIZATION, authorizationHeader())
            .retrieve()
            .body(OccupanciesResponse.class));

        if (response == null) {
            throw invalidResponse();
        }
        try {
            List<CatedraOccupancy> occupancies = response.occupancies().stream()
                .map(occupancy -> new CatedraOccupancy(
                    occupancy.date(),
                    occupancy.startTime(),
                    occupancy.status(),
                    occupancy.expiresAt()
                ))
                .toList();
            return new CatedraOccupancies(
                Objects.requireNonNull(response.professionalId(), "professionalId"),
                Objects.requireNonNull(response.from(), "from"),
                Objects.requireNonNull(response.to(), "to"),
                occupancies
            );
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new CatedraIntegrationException(
                CatedraIntegrationException.Kind.INVALID_RESPONSE,
                "The catedra occupancies response contains invalid or missing fields."
            );
        }
    }

    private <T> T execute(IntegrationCall<T> call) {
        requireConfiguration();
        try {
            return call.run();
        } catch (RestClientResponseException exception) {
            throw translateStatus(exception.getStatusCode());
        } catch (ResourceAccessException exception) {
            throw new CatedraIntegrationException(
                containsTimeout(exception)
                    ? CatedraIntegrationException.Kind.TIMEOUT
                    : CatedraIntegrationException.Kind.UNAVAILABLE,
                containsTimeout(exception)
                    ? "The catedra REST request timed out."
                    : "The catedra REST service could not be reached.",
                exception
            );
        } catch (RestClientException exception) {
            throw new CatedraIntegrationException(
                CatedraIntegrationException.Kind.INVALID_RESPONSE,
                "The catedra REST response could not be read.",
                exception
            );
        }
    }

    private CatedraIntegrationException translateStatus(HttpStatusCode status) {
        if (status.value() == 401 || status.value() == 403) {
            return new CatedraIntegrationException(
                CatedraIntegrationException.Kind.AUTHENTICATION,
                "The catedra REST service rejected the technical credentials."
            );
        }
        if (status.is4xxClientError()) {
            return new CatedraIntegrationException(
                CatedraIntegrationException.Kind.REQUEST_REJECTED,
                "The catedra REST service rejected the request (HTTP " + status.value() + ")."
            );
        }
        return new CatedraIntegrationException(
            CatedraIntegrationException.Kind.REMOTE_FAILURE,
            "The catedra REST service returned HTTP " + status.value() + "."
        );
    }

    private URI endpoint(String path) {
        return endpointBuilder(path).build().toUri();
    }

    private URI endpoint(String path, long professionalId, LocalDate from, LocalDate to) {
        return endpointBuilder(path)
            .queryParam("professionalId", professionalId)
            .queryParam("from", from)
            .queryParam("to", to)
            .build()
            .encode()
            .toUri();
    }

    private UriComponentsBuilder endpointBuilder(String path) {
        requireConfiguration();
        String baseUrl = properties.baseUrl().trim().replaceAll("/+$", "");
        URI baseUri;
        try {
            baseUri = URI.create(baseUrl);
        } catch (IllegalArgumentException exception) {
            throw new CatedraIntegrationException(
                CatedraIntegrationException.Kind.CONFIGURATION,
                "CATEDRA_REST_BASE_URL must be a valid absolute HTTP(S) URL."
            );
        }
        if (baseUri.getScheme() == null
            || !(baseUri.getScheme().equalsIgnoreCase("http")
                || baseUri.getScheme().equalsIgnoreCase("https"))
            || baseUri.getHost() == null
            || baseUri.getUserInfo() != null
            || baseUri.getQuery() != null
            || baseUri.getFragment() != null) {
            throw new CatedraIntegrationException(
                CatedraIntegrationException.Kind.CONFIGURATION,
                "CATEDRA_REST_BASE_URL must be an absolute HTTP(S) URL without credentials or query."
            );
        }
        return UriComponentsBuilder.fromUri(baseUri).path(path);
    }

    private String authorizationHeader() {
        String token = properties.technicalJwt().trim();
        if (token.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return token;
        }
        return "Bearer " + token;
    }

    private void requireConfiguration() {
        if (properties.baseUrl() == null || properties.baseUrl().isBlank()) {
            throw new CatedraIntegrationException(
                CatedraIntegrationException.Kind.CONFIGURATION,
                "CATEDRA_REST_BASE_URL is not configured."
            );
        }
        if (properties.technicalJwt() == null || properties.technicalJwt().isBlank()) {
            throw new CatedraIntegrationException(
                CatedraIntegrationException.Kind.CONFIGURATION,
                "CATEDRA_TECHNICAL_JWT is not configured."
            );
        }
    }

    private boolean containsTimeout(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }

    private CatedraIntegrationException invalidResponse() {
        return new CatedraIntegrationException(
            CatedraIntegrationException.Kind.INVALID_RESPONSE,
            "The catedra REST service returned an empty response."
        );
    }

    @FunctionalInterface
    private interface IntegrationCall<T> {
        T run();
    }

    private record SnapshotResponse(
        Long snapshotVersion,
        Instant generatedAt,
        List<CategoryResponse> professionalCategories,
        List<ProfessionalResponse> professionals,
        List<ScheduleResponse> weeklySchedules
    ) {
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

    private record OccupanciesResponse(
        Long professionalId,
        LocalDate from,
        LocalDate to,
        List<OccupancyResponse> occupancies
    ) {
    }

    private record OccupancyResponse(
        LocalDate date,
        LocalTime startTime,
        CatedraOccupancy.Status status,
        Instant expiresAt
    ) {
    }
}
