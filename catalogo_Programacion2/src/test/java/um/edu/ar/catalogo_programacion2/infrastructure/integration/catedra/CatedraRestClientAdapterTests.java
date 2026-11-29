package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraOccupancy;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraSnapshot;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

class CatedraRestClientAdapterTests {

    private static final String BASE_URL = "http://catedra.test:8090";
    private static final String TOKEN = "test-technical-jwt";

    @Test
    void fetchesAndMapsSnapshotWithTechnicalBearerToken() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CatedraRestClientAdapter adapter = new CatedraRestClientAdapter(
            builder.build(),
            properties(BASE_URL, TOKEN)
        );
        server.expect(requestTo(BASE_URL + "/api/synchronization/snapshot"))
            .andExpect(method(GET))
            .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN))
            .andRespond(withSuccess("""
                {
                  "snapshotVersion": 7,
                  "generatedAt": "2026-09-10T13:44:59Z",
                  "professionalCategories": [{
                    "id": 1,
                    "name": "Clinica medica",
                    "description": "Atencion general",
                    "enabled": true,
                    "createdAt": "2026-07-01T12:00:00Z",
                    "updatedAt": "2026-09-10T13:40:00Z"
                  }],
                  "professionals": [{
                    "id": 15,
                    "categoryId": 1,
                    "firstName": "Ana",
                    "lastName": "Gomez",
                    "enabled": true,
                    "createdAt": "2026-07-01T12:00:00Z",
                    "updatedAt": "2026-09-10T13:40:00Z"
                  }],
                  "weeklySchedules": [{
                    "id": 21,
                    "professionalId": 15,
                    "dayOfWeek": "MONDAY",
                    "startTime": "09:00:00",
                    "endTime": "12:00:00",
                    "slotDurationMinutes": 30,
                    "enabled": true,
                    "createdAt": "2026-07-01T12:00:00Z",
                    "updatedAt": "2026-09-10T13:40:00Z"
                  }]
                }
                """, MediaType.APPLICATION_JSON));

        CatedraSnapshot snapshot = adapter.fetchSnapshot();

        assertThat(snapshot.snapshotVersion()).isEqualTo(7);
        assertThat(snapshot.professionalCategories()).hasSize(1);
        assertThat(snapshot.professionals().getFirst().categoryId()).isEqualTo(1);
        assertThat(snapshot.weeklySchedules().getFirst().startTime()).isEqualTo(LocalTime.of(9, 0));
        server.verify();
    }

    @Test
    void fetchesOccupanciesWithRequiredQueryParameters() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CatedraRestClientAdapter adapter = new CatedraRestClientAdapter(
            builder.build(),
            properties(BASE_URL, TOKEN)
        );
        server.expect(requestTo(BASE_URL + "/api/appointment-occupancies?professionalId=15&from=2026-09-14&to=2026-09-15"))
            .andExpect(method(GET))
            .andExpect(queryParam("professionalId", "15"))
            .andExpect(queryParam("from", "2026-09-14"))
            .andExpect(queryParam("to", "2026-09-15"))
            .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN))
            .andRespond(withSuccess("""
                {
                  "professionalId": 15,
                  "from": "2026-09-14",
                  "to": "2026-09-15",
                  "occupancies": [{
                    "date": "2026-09-14",
                    "startTime": "09:00:00",
                    "status": "HELD",
                    "expiresAt": "2026-09-10T14:44:50Z"
                  }]
                }
                """, MediaType.APPLICATION_JSON));

        var occupancies = adapter.fetchOccupancies(
            15,
            LocalDate.parse("2026-09-14"),
            LocalDate.parse("2026-09-15")
        );

        assertThat(occupancies.professionalId()).isEqualTo(15);
        assertThat(occupancies.occupancies()).singleElement()
            .satisfies(occupancy -> assertThat(occupancy.status()).isEqualTo(CatedraOccupancy.Status.HELD));
        server.verify();
    }

    @Test
    void translatesUnauthorizedResponseWithoutExposingResponseBody() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CatedraRestClientAdapter adapter = new CatedraRestClientAdapter(
            builder.build(),
            properties(BASE_URL, TOKEN)
        );
        server.expect(requestTo(BASE_URL + "/api/synchronization/snapshot"))
            .andRespond(withStatus(UNAUTHORIZED)
                .contentType(MediaType.TEXT_PLAIN)
                .body("credential rejected"));

        assertThatThrownBy(adapter::fetchSnapshot)
            .isInstanceOfSatisfying(CatedraIntegrationException.class, exception -> {
                assertThat(exception.kind()).isEqualTo(CatedraIntegrationException.Kind.AUTHENTICATION);
                assertThat(exception.getMessage()).doesNotContain(TOKEN, "credential rejected");
            });
        server.verify();
    }

    @Test
    void translatesRemoteServerFailure() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CatedraRestClientAdapter adapter = new CatedraRestClientAdapter(
            builder.build(),
            properties(BASE_URL, TOKEN)
        );
        server.expect(requestTo(BASE_URL + "/api/synchronization/snapshot"))
            .andRespond(withStatus(SERVICE_UNAVAILABLE));

        assertThatThrownBy(adapter::fetchSnapshot)
            .isInstanceOfSatisfying(CatedraIntegrationException.class, exception ->
                assertThat(exception.kind()).isEqualTo(CatedraIntegrationException.Kind.REMOTE_FAILURE)
            );
        server.verify();
    }

    @Test
    void rejectsMalformedSnapshotResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CatedraRestClientAdapter adapter = new CatedraRestClientAdapter(
            builder.build(),
            properties(BASE_URL, TOKEN)
        );
        server.expect(requestTo(BASE_URL + "/api/synchronization/snapshot"))
            .andRespond(withSuccess("{\"snapshotVersion\": 7}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(adapter::fetchSnapshot)
            .isInstanceOfSatisfying(CatedraIntegrationException.class, exception ->
                assertThat(exception.kind()).isEqualTo(CatedraIntegrationException.Kind.INVALID_RESPONSE)
            );
        server.verify();
    }

    @Test
    void rejectsIncompleteTechnicalConfigurationBeforeMakingRequest() {
        CatedraRestProperties configuredProperties = properties(BASE_URL, TOKEN);
        CatedraRestClientAdapter adapter = new CatedraRestClientAdapter(
            RestClient.builder().build(),
            properties(BASE_URL, "")
        );

        assertThatThrownBy(adapter::fetchSnapshot)
            .isInstanceOfSatisfying(CatedraIntegrationException.class, exception ->
                assertThat(exception.kind()).isEqualTo(CatedraIntegrationException.Kind.CONFIGURATION)
            );
        assertThat(configuredProperties.toString()).doesNotContain(BASE_URL, TOKEN);
    }

    @Test
    void rejectsInvalidDateRangeWithoutCallingRemoteService() {
        CatedraRestClientAdapter adapter = new CatedraRestClientAdapter(
            RestClient.builder().build(),
            properties(BASE_URL, TOKEN)
        );

        assertThatThrownBy(() -> adapter.fetchOccupancies(
            15,
            LocalDate.parse("2026-09-15"),
            LocalDate.parse("2026-09-14")
        )).isInstanceOf(IllegalArgumentException.class);
    }

    private CatedraRestProperties properties(String baseUrl, String token) {
        return new CatedraRestProperties(baseUrl, token, Duration.ofSeconds(3), Duration.ofSeconds(5));
    }
}
