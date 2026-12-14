package com.argus.riskengine.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.socket.EnableWebSocketSecurity;
import org.springframework.security.messaging.access.intercept.MessageMatcherDelegatingAuthorizationManager;


@Configuration
@EnableWebSocketSecurity
public class WebSocketSecurityConfig {
    @Bean
    ChannelInterceptor csrfChannelInterceptor() {
        return new ChannelInterceptor() {
        };
    }

    @Bean
    AuthorizationManager<Message<?>> messageAuthorizationManager(MessageMatcherDelegatingAuthorizationManager.Builder message) {
        message.nullDestMatcher()
               .authenticated()
               .simpSubscribeDestMatchers("/user/queue/notifications")
               .authenticated()
               .simpSubscribeDestMatchers("/topic/decisions")
               .authenticated()
               .anyMessage()
               .denyAll();
        return message.build();
    }
}
