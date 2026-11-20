package com.argus.riskengine.security;

import io.jsonwebtoken.JwtException;
import org.jspecify.annotations.Nullable;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;


@Service
public class JwtChannelInterceptor implements ChannelInterceptor {
    private final JwtTokenAuthenticator jwtTokenAuthenticator;

    public JwtChannelInterceptor(JwtTokenAuthenticator jwtTokenAuthenticator) {
        this.jwtTokenAuthenticator = jwtTokenAuthenticator;
    }

    @Override
    public @Nullable Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor header = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (header == null) {
            throw new MessageDeliveryException("Unable to extract auth header");
        }
        if (StompCommand.CONNECT.equals(header.getCommand())) {
            String authHeader = header.getFirstNativeHeader("Authorization");
            if (authHeader == null) {
                throw new MessageDeliveryException("Unable to extract authorization header");
            }
            if (!authHeader.startsWith("Bearer ")) {
                throw new MessageDeliveryException("Authorization header must use Bearer authentication");
            }
            String token = authHeader.substring(7);
            if (!StringUtils.hasText(token)) {
                throw new MessageDeliveryException("Invalid token");
            }
            Authentication authenticated;
            try {
                authenticated = jwtTokenAuthenticator.authenticate(token);
            } catch (JwtException | IllegalArgumentException ex) {
                throw new MessageDeliveryException(message, ex);
            }
            header.setUser(authenticated);
        }
        return message;
    }
}
