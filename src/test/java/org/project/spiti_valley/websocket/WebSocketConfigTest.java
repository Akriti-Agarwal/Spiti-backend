package org.project.spiti_valley.websocket;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.spiti_valley.auth.security.JwtService;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.StompWebSocketEndpointRegistration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WebSocketConfigTest {
    private JwtService jwt;
    private TripAccessService access;
    private UserDetailsService users;
    private WebSocketConfig config;

    @BeforeEach
    void setUp() {
        jwt = mock(JwtService.class); access = mock(TripAccessService.class);
        users = mock(UserDetailsService.class);
        config = new WebSocketConfig(access, jwt, users, mock(org.springframework.context.ApplicationEventPublisher.class));
    }

    @Test
    void connectAuthenticatesBearerToken() {
        var details = User.withUsername("member@example.com").password("x").authorities("ROLE_USER").build();
        when(jwt.extractUsername("valid")).thenReturn("member@example.com");
        when(jwt.isTokenValid("valid", details)).thenReturn(true);
        when(users.loadUserByUsername("member@example.com")).thenReturn(details);
        StompHeaderAccessor accessor = StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.CONNECT);
        accessor.addNativeHeader("Authorization", "Bearer valid");
        ReflectionTestUtils.invokeMethod(config, "authenticate", accessor);
        assertNotNull(accessor.getUser());
        assertEquals("member@example.com", accessor.getUser().getName());
    }

    @Test
    void rejectsUnauthenticatedConnectAndCrossTripSubscription() {
        StompHeaderAccessor unauthenticated = StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.CONNECT);
        assertThrows(AccessDeniedException.class, () -> ReflectionTestUtils.invokeMethod(config, "authenticate", unauthenticated));
        StompHeaderAccessor subscription = StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.SUBSCRIBE);
        subscription.setDestination("/topic/location/8");
        assertThrows(AccessDeniedException.class, () -> ReflectionTestUtils.invokeMethod(config, "authorizeSubscription", subscription));
    }

    @Test
    void rejectsInvalidJwtAndMembershipDeniedSubscriptions() {
        when(jwt.extractUsername("bad")).thenThrow(new IllegalArgumentException("invalid"));
        StompHeaderAccessor invalid = StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.CONNECT);
        invalid.addNativeHeader("Authorization", "Bearer bad");
        assertThrows(AccessDeniedException.class, () -> ReflectionTestUtils.invokeMethod(config, "authenticate", invalid));

        StompHeaderAccessor subscription = StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.SUBSCRIBE);
        subscription.setDestination("/topic/location/8");
        subscription.setUser(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("member@example.com", "x"));
        doThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN))
                .when(access).requireApprovedMember("member@example.com", 8L);
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> ReflectionTestUtils.invokeMethod(config, "authorizeSubscription", subscription));
    }

    @Test
    void authorizedSubscriptionChecksExactTripAndRejectsMalformedDestinations() {
        StompHeaderAccessor subscription = StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.SUBSCRIBE);
        subscription.setDestination("/topic/location/8");
        subscription.setUser(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("member@example.com", "x"));
        ReflectionTestUtils.invokeMethod(config, "authorizeSubscription", subscription);
        verify(access).requireApprovedMember("member@example.com", 8L);
        subscription.setDestination("/topic/location/8/other");
        assertThrows(AccessDeniedException.class, () -> ReflectionTestUtils.invokeMethod(config, "authorizeSubscription", subscription));
    }

    @Test void sendAllowsOnlyAuthorizedChatApplicationDestinationAndRejectsBrokerSpoofing(){
        var principal=new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("member@example.com","x");
        var chat=StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.SEND);chat.setDestination("/app/chat/8/send");chat.setUser(principal);
        ReflectionTestUtils.invokeMethod(config,"authorizeSend",chat);verify(access).requireApprovedMember("member@example.com",8L);
        var spoof=StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.SEND);spoof.setDestination("/topic/chat/8");spoof.setUser(principal);
        assertThrows(AccessDeniedException.class,()->ReflectionTestUtils.invokeMethod(config,"authorizeSend",spoof));
    }
    @Test void rejectsUnapprovedChatSubscription(){var s=StompHeaderAccessor.create(org.springframework.messaging.simp.stomp.StompCommand.SUBSCRIBE);s.setDestination("/topic/chat/8");s.setUser(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("x@y.z","x"));doThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN)).when(access).requireApprovedMember("x@y.z",8L);assertThrows(org.springframework.web.server.ResponseStatusException.class,()->ReflectionTestUtils.invokeMethod(config,"authorizeSubscription",s));}

    @Test
    void sockJsEndpointUsesOnlyConfiguredExactOrigins() {
        StompEndpointRegistry registry = mock(StompEndpointRegistry.class);
        StompWebSocketEndpointRegistration endpoint = mock(StompWebSocketEndpointRegistration.class);
        when(registry.addEndpoint("/ws")).thenReturn(endpoint);
        when(endpoint.setAllowedOrigins("https://tripsync.example", "https://admin.tripsync.example")).thenReturn(endpoint);
        ReflectionTestUtils.setField(config, "frontendUrl", "https://tripsync.example, https://admin.tripsync.example");

        config.registerStompEndpoints(registry);

        verify(registry).addEndpoint("/ws");
        verify(endpoint).setAllowedOrigins("https://tripsync.example", "https://admin.tripsync.example");
        verify(endpoint, never()).setAllowedOriginPatterns(any(String[].class));
    }
}
