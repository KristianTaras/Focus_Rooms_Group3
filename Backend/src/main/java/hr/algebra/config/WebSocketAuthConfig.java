package hr.algebra.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

// Adds connection authentication without changing WebSocketConfig
@Configuration
public class WebSocketAuthConfig implements WebSocketMessageBrokerConfigurer {

    private final StompAuthInterceptor authInterceptor;

    public WebSocketAuthConfig(StompAuthInterceptor authInterceptor) { this.authInterceptor = authInterceptor; }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authInterceptor);
    }
}
