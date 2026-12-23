package com.joutio.notification.infrastructure.out.push;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.joutio.notification.application.port.out.PushSenderPort;
import com.joutio.notification.domain.model.NotificationType;
import com.joutio.notification.domain.model.PushDelivery;
import com.joutio.notification.domain.model.PushOutcome;
import com.joutio.notification.domain.model.PushOutcomeStatus;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Service de push d'Expo : envoi, puis reçu. Le jeton d'accès Expo reste côté serveur. */
@Component
@SecondaryAdapter
public class ExpoPushAdapter implements PushSenderPort {

    private static final Logger log = LoggerFactory.getLogger(ExpoPushAdapter.class);
    private static final URI EXPO_PUSH_API = URI.create("https://exp.host/--/api/v2/push/");
    private static final long MAX_TIME_TO_LIVE_SECONDS = 3600;
    private static final Set<String> KNOWN_ERRORS = Set.of(
            "DeviceNotRegistered",
            "MessageRateExceeded",
            "MessageTooBig",
            "InvalidCredentials",
            "MismatchSenderId");

    private final ObjectMapper mapper;
    private final String accessToken;
    private final HttpClient client;
    private final URI base;

    @Autowired
    public ExpoPushAdapter(ObjectMapper mapper, @Value("${joutio.push.expo.access-token:}") String accessToken) {
        this(mapper,
                accessToken,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build(),
                EXPO_PUSH_API);
    }

    ExpoPushAdapter(ObjectMapper mapper, String accessToken, HttpClient client, URI base) {
        this.mapper = mapper;
        this.accessToken = accessToken;
        this.client = client;
        this.base = base;
    }

    /** Ce que l'app lit pour router le toucher sur la notification. */
    record PushData(String notificationId, String userId, String type, String sourceId, String gameId, String expiresAt) {

        static PushData of(PushDelivery delivery) {
            String gameId = null;
            if (delivery.gameId() != null) {
                gameId = delivery.gameId().value();
            }
            return new PushData(
                    delivery.notificationId().value(),
                    delivery.recipientId().value(),
                    delivery.type().name(),
                    delivery.sourceId().value(),
                    gameId,
                    delivery.expiresAt().toString());
        }
    }

    record Message(String to, String title, String body, String sound, String priority, String channelId, long ttl,
                   PushData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Details(String error) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ticket(String status, String id, Details details) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SendResponse(Ticket data) {
    }

    record ReceiptRequest(List<String> ids) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ReceiptResponse(Map<String, Ticket> data) {
    }

    @Override
    public PushOutcome send(PushDelivery delivery) {
        long timeToLive = Duration.between(Instant.now(), delivery.expiresAt()).getSeconds();
        if (timeToLive <= 0) {
            return PushOutcome.of(PushOutcomeStatus.REJECTED);
        }
        Message message = new Message(
                delivery.token().value(),
                "Joutio",
                body(delivery),
                "default",
                "high",
                "challenges",
                Math.min(timeToLive, MAX_TIME_TO_LIVE_SECONDS),
                PushData.of(delivery));
        try {
            HttpResponse<String> response = post("send", message);
            if (response.statusCode() != 200) {
                return httpFailure(response.statusCode());
            }
            Ticket ticket = mapper.readValue(response.body(), SendResponse.class).data();
            if (ticket == null) {
                return PushOutcome.of(PushOutcomeStatus.RETRY);
            }
            if ("ok".equals(ticket.status()) && ticket.id() != null) {
                return PushOutcome.accepted(ticket.id());
            }
            return failure(ticket);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return PushOutcome.of(PushOutcomeStatus.RETRY);
        } catch (IOException unreachable) {
            return PushOutcome.of(PushOutcomeStatus.RETRY);
        }
    }

    @Override
    public PushOutcome receipt(String ticketId) {
        try {
            HttpResponse<String> response = post("getReceipts", new ReceiptRequest(List.of(ticketId)));
            if (response.statusCode() != 200) {
                return httpFailure(response.statusCode());
            }
            Map<String, Ticket> receipts = mapper.readValue(response.body(), ReceiptResponse.class).data();
            Ticket receipt = null;
            if (receipts != null) {
                receipt = receipts.get(ticketId);
            }
            if (receipt == null) {
                return PushOutcome.of(PushOutcomeStatus.RETRY);
            }
            if ("ok".equals(receipt.status())) {
                return PushOutcome.of(PushOutcomeStatus.DELIVERED);
            }
            return failure(receipt);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return PushOutcome.of(PushOutcomeStatus.RETRY);
        } catch (IOException unreachable) {
            return PushOutcome.of(PushOutcomeStatus.RETRY);
        }
    }

    private static String body(PushDelivery delivery) {
        if (delivery.type() == NotificationType.WIZZ) {
            return "Ton adversaire t'attend dans le salon.";
        }
        if (delivery.gameId() == null) {
            return "Tu as reçu un nouveau défi.";
        }
        return "Ton adversaire te propose une revanche.";
    }

    private HttpResponse<String> post(String path, Object body) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(base.resolve(path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
        if (!accessToken.isBlank()) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        String json = mapper.writeValueAsString(body);
        return client.send(request.POST(HttpRequest.BodyPublishers.ofString(json)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static PushOutcome httpFailure(int statusCode) {
        log.warn("Expo push HTTP status {}", statusCode);
        if (statusCode == 429 || statusCode >= 500) {
            return PushOutcome.of(PushOutcomeStatus.RETRY);
        }
        return PushOutcome.of(PushOutcomeStatus.REJECTED);
    }

    private static PushOutcome failure(Ticket ticket) {
        String error = "unknown";
        if (ticket.details() != null && KNOWN_ERRORS.contains(ticket.details().error())) {
            error = ticket.details().error();
        }
        PushOutcomeStatus status = switch (error) {
            case "DeviceNotRegistered" -> PushOutcomeStatus.INVALID_TOKEN;
            case "MessageRateExceeded" -> PushOutcomeStatus.RETRY;
            default -> PushOutcomeStatus.REJECTED;
        };
        log.warn("Expo push failure {} ({})", status, error);
        return PushOutcome.of(status);
    }
}
