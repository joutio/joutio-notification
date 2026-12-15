package com.joutio.notification.infrastructure.out.push;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.joutio.notification.domain.identifier.InstallationIdentifier;
import com.joutio.notification.domain.identifier.NotificationIdentifier;
import com.joutio.notification.domain.identifier.NotificationSourceIdentifier;
import com.joutio.notification.domain.identifier.PlayerIdentifier;
import com.joutio.notification.domain.identifier.PushDeliveryIdentifier;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.PushDelivery;
import com.joutio.notification.domain.model.PushOutcome;
import com.joutio.notification.domain.model.PushOutcomeStatus;
import com.joutio.notification.domain.model.PushToken;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExpoPushAdapterTest {

    private final HttpClient client = mock(HttpClient.class);
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private final ExpoPushAdapter adapter = new ExpoPushAdapter(mapper, "secret", client, URI.create("https://example.test/"));
    private final PushDelivery wizz = new PushDelivery(
            new PushDeliveryIdentifier("n:installation-0001"),
            new NotificationIdentifier("n"),
            new PlayerIdentifier("player-1"),
            new InstallationIdentifier("installation-0001"),
            new PushToken("ExpoPushToken[abc]"),
            NotificationType.WIZZ,
            new NotificationSourceIdentifier("room-1"),
            null,
            Instant.now().plusSeconds(10),
            null,
            1,
            Instant.now());

    @SuppressWarnings("unchecked")
    private void respond(int statusCode, String body) throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(statusCode);
        when(response.body()).thenReturn(body);
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);
    }

    @Test
    void ticketIsAccepted_andTheAccessTokenStaysServerSide() throws Exception {
        respond(200, "{\"data\":{\"status\":\"ok\",\"id\":\"ticket\"}}");

        PushOutcome outcome = adapter.send(wizz);

        assertThat(outcome).isEqualTo(PushOutcome.accepted("ticket"));
        ArgumentCaptor<HttpRequest> request = ArgumentCaptor.forClass(HttpRequest.class);
        verify(client).send(request.capture(), any());
        assertThat(request.getValue().headers().firstValue("Authorization")).contains("Bearer secret");
        assertThat(request.getValue().uri()).hasToString("https://example.test/send");
    }

    @Test
    void invalidTokenReceipt_ignoresUnknownFields() throws Exception {
        respond(200, "{\"data\":{\"ticket\":{\"status\":\"error\",\"message\":\"unregistered\","
                + "\"details\":{\"error\":\"DeviceNotRegistered\"}}}}");

        assertThat(adapter.receipt("ticket").status()).isEqualTo(PushOutcomeStatus.INVALID_TOKEN);
    }

    @Test
    void missingReceiptIsRetried() throws Exception {
        respond(200, "{\"data\":{}}");

        assertThat(adapter.receipt("ticket").status()).isEqualTo(PushOutcomeStatus.RETRY);
    }

    @Test
    void rateLimitAndServerErrorsRetry_butBadCredentialsDoNot() throws Exception {
        respond(429, "");
        assertThat(adapter.send(wizz).status()).isEqualTo(PushOutcomeStatus.RETRY);
        respond(503, "");
        assertThat(adapter.send(wizz).status()).isEqualTo(PushOutcomeStatus.RETRY);
        respond(401, "");
        assertThat(adapter.send(wizz).status()).isEqualTo(PushOutcomeStatus.REJECTED);
    }

    @Test
    void payloadCarriesTheIsoExpiry_andAShortTimeToLive() throws Exception {
        ExpoPushAdapter.Message message = new ExpoPushAdapter.Message(
                wizz.token().value(), "Joutio", "Revanche", "default", "high", "challenges", 9,
                ExpoPushAdapter.PushData.of(wizz));

        JsonNode tree = mapper.readTree(mapper.writeValueAsString(message));

        assertThat(tree.at("/data/expiresAt").asText()).isEqualTo(wizz.expiresAt().toString());
        assertThat(tree.at("/data/type").asText()).isEqualTo("WIZZ");
        assertThat(tree.get("ttl").asInt()).isLessThan(10);
    }
}
