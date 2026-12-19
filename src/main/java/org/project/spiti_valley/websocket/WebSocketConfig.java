package org.project.spiti_valley.websocket;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.security.JwtService;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@EnableWebSocketMessageBroker
@Configuration
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final TripAccessService tripAccess;
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final ApplicationEventPublisher eventPublisher;

    private final ConcurrentHashMap<String, SessionIdentity> sessions = new ConcurrentHashMap<>();

    @Value("${FRONTEND_URL:http://localhost:5173}")
    private String frontendUrl;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        String[] allowedOrigins = java.util.Arrays.stream(frontendUrl.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toArray(String[]::new);
        registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins).withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) return message;

                if (accessor.getCommand() == StompCommand.CONNECT) authenticate(accessor);
                if (accessor.getCommand() == StompCommand.SUBSCRIBE) authorizeSubscription(accessor);
                if (accessor.getCommand() == StompCommand.SEND) authorizeSend(accessor);
                if (accessor.getCommand() == StompCommand.UNSUBSCRIBE) removeSubscription(accessor);
                return message;
            }
        });
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (!StringUtils.hasText(header) || !header.startsWith("Bearer ")) {
            throw new AccessDeniedException("Authentication required");
        }
        try {
            String token = header.substring(7);
            String username = jwtService.extractUsername(token);
            UserDetails details = userDetailsService.loadUserByUsername(username);
            if (!jwtService.isTokenValid(token, details)) throw new AccessDeniedException("Invalid token");
            accessor.setUser(new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
        } catch (RuntimeException ex) {
            if (ex instanceof AccessDeniedException denied) throw denied;
            throw new AccessDeniedException("Invalid or expired token");
        }
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null || !(destination.matches("/topic/location/[1-9][0-9]*")
                || destination.matches("/topic/sos/[1-9][0-9]*") || destination.matches("/topic/chat/[1-9][0-9]*"))) {
            throw new AccessDeniedException("Subscription is not allowed");
        }
        if (accessor.getUser() == null) throw new AccessDeniedException("Authentication required");
        String[] parts = destination.split("/");
        Long tripId = Long.valueOf(parts[3]);
        tripAccess.requireApprovedMember(accessor.getUser().getName(), tripId);

        if (destination.startsWith("/topic/location/")) {
            String sessionId = accessor.getSessionId();
            if (sessionId != null) sessions.compute(sessionId, (key, old) -> {
                SessionIdentity identity = old == null
                        ? new SessionIdentity(accessor.getUser().getName(), ConcurrentHashMap.newKeySet()) : old;
                identity.tripIds().add(tripId);
                return identity;
            });
        }
    }

    private void authorizeSend(StompHeaderAccessor accessor) {
        String destination=accessor.getDestination();
        if(destination==null || !destination.matches("/app/chat/[1-9][0-9]*/send"))
            throw new AccessDeniedException("Client may only send chat messages to an application destination");
        if(accessor.getUser()==null) throw new AccessDeniedException("Authentication required");
        String[] parts=destination.split("/");
        tripAccess.requireApprovedMember(accessor.getUser().getName(),Long.valueOf(parts[3]));
    }

    private void removeSubscription(StompHeaderAccessor accessor) {
        // Without the original destination, track cleanup at session disconnect; no premature offline flip.
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        SessionIdentity identity = sessions.remove(event.getSessionId());
        if (identity != null) identity.tripIds().forEach(id -> {
            boolean stillSubscribed = sessions.values().stream().anyMatch(other ->
                    other.email().equals(identity.email()) && other.tripIds().contains(id));
            if (!stillSubscribed) eventPublisher.publishEvent(new LocationSharingDisconnectedEvent(identity.email(), id));
        });
    }

    private record SessionIdentity(String email, Set<Long> tripIds) {}
}
