package hr.algebra.config;

import hr.algebra.service.RoomLifecycleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Periodically checks which rooms should be started or closed.
// Can be turned off with rooms.scheduler.enabled=false (e.g. in tests).
@Component
@ConditionalOnProperty(name = "rooms.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class RoomScheduler {

    private static final Logger log = LoggerFactory.getLogger(RoomScheduler.class);

    private final RoomLifecycleService lifecycle;

    public RoomScheduler(RoomLifecycleService lifecycle) { this.lifecycle = lifecycle; }

    @Scheduled(fixedRateString = "${rooms.scheduler.rate-ms:15000}")
    public void run() {
        RoomLifecycleService.Result result = lifecycle.processDueRooms();
        if (result.started() > 0 || result.closed() > 0) {
            log.info("Room scheduler: {} started, {} closed", result.started(), result.closed());
        }
    }
}
