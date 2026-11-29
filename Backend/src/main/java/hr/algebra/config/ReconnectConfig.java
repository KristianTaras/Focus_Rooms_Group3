package hr.algebra.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class ReconnectConfig {

    // Own small executor, so it does not clash with the WebSocket broker's TaskScheduler
    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService reconnectExecutor() {
        return Executors.newSingleThreadScheduledExecutor();
    }
}
