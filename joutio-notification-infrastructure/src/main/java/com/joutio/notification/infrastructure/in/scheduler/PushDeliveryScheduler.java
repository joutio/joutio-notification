package com.joutio.notification.infrastructure.in.scheduler;

import com.joutio.notification.application.service.PushDeliveryService;
import jakarta.annotation.PreDestroy;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Vide la file des livraisons push hors du thread du planificateur (appels HTTP), et purge le journal chaque jour. */
@Component
@PrimaryAdapter
public class PushDeliveryScheduler {

    private final PushDeliveryService delivery;
    private final AtomicBoolean draining = new AtomicBoolean();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon(true).name("push-delivery").factory());

    public PushDeliveryScheduler(PushDeliveryService delivery) {
        this.delivery = delivery;
    }

    @Scheduled(fixedDelayString = "${joutio.push.expo.poll-interval:2s}")
    public void deliver() {
        if (!draining.compareAndSet(false, true)) {
            return;
        }
        worker.execute(() -> {
            try {
                delivery.drain();
            } finally {
                draining.set(false);
            }
        });
    }

    @Scheduled(fixedDelayString = "P1D")
    public void purge() {
        delivery.purge();
    }

    @PreDestroy
    public void stop() {
        worker.shutdownNow();
    }
}
