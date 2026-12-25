package com.realestate.auth.service;

import com.realestate.auth.config.JwtUtil;
import com.realestate.auth.dto.AuthResponse;
import com.realestate.auth.dto.LoginRequest;
import com.realestate.auth.dto.RegisterRequest;
import com.realestate.auth.dto.UserProfilePayload;
import com.realestate.auth.entity.AuthUser;
import com.realestate.auth.entity.Role;
import com.realestate.auth.exception.ApiException;
import com.realestate.auth.repository.AuthUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class AuthServiceTest {

    @Mock
    private AuthUserRepository authUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestBodyUriSpec postUriSpec;

    @Mock
    private RestClient.RequestBodySpec postBodySpec;

    @Mock
    private RestClient.RequestHeadersUriSpec getUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec getHeadersSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(authUserRepository, passwordEncoder, jwtUtil, restClient);
        ReflectionTestUtils.setField(authService, "userServiceUrl", "http://user-service");
        ReflectionTestUtils.setField(authService, "internalApiKey", "test-internal-key");
    }

    @Test
    void register_success_savesUserCreatesProfileAndReturnsJwt() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("NewUser@RealEstate.com");
        req.setPassword("Pass@123");
        req.setFullName("New Customer");
        req.setPhone("9876543210");
        req.setRole("CUSTOMER");
        req.setCity("Vijayawada");

        when(authUserRepository.existsByEmail("newuser@realestate.com")).thenReturn(false);
        when(passwordEncoder.encode("Pass@123")).thenReturn("hashed-pw");
        when(authUserRepository.save(any(AuthUser.class))).thenAnswer(inv -> {
            AuthUser u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        when(restClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(postBodySpec);
        when(postBodySpec.header(anyString(), any(String[].class))).thenReturn(postBodySpec);
        when(postBodySpec.body(any(UserProfilePayload.class))).thenReturn(postBodySpec);
        when(postBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(ResponseEntity.status(HttpStatus.CREATED).build());
        when(jwtUtil.generateToken(10L, "newuser@realestate.com", "CUSTOMER")).thenReturn("jwt-token-10");

        AuthResponse response = authService.register(req);

        assertEquals("jwt-token-10", response.getToken());
        assertEquals(10L, response.getUserId());
        assertEquals("CUSTOMER", response.getRole());
        verify(authUserRepository).save(any(AuthUser.class));
    }

    @Test
    void register_duplicateEmail_throwsBadRequest() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("dup@realestate.com");
        req.setRole("CUSTOMER");
        when(authUserRepository.existsByEmail("dup@realestate.com")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> authService.register(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(authUserRepository, never()).save(any());
    }

    @Test
    void register_adminRole_blocked() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("hacker@realestate.com");
        req.setRole("ADMIN");
        when(authUserRepository.existsByEmail("hacker@realestate.com")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> authService.register(req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void login_success_returnsTokenAndFullName() {
        AuthUser user = new AuthUser();
        user.setId(2L);
        user.setEmail("agent1@realestate.com");
        user.setPasswordHash("hashed");
        user.setRole(Role.AGENT);
        user.setEnabled(true);

        UserProfilePayload profile = new UserProfilePayload();
        profile.setFullName("Ravi Kumar");

        when(authUserRepository.findByEmail("agent1@realestate.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Agent@123", "hashed")).thenReturn(true);
        when(restClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(getHeadersSpec);
        when(getHeadersSpec.header(anyString(), any(String[].class))).thenReturn(getHeadersSpec);
        when(getHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(UserProfilePayload.class)).thenReturn(profile);
        when(jwtUtil.generateToken(2L, "agent1@realestate.com", "AGENT")).thenReturn("agent-jwt");

        LoginRequest login = new LoginRequest();
        login.setEmail("agent1@realestate.com");
        login.setPassword("Agent@123");

        AuthResponse res = authService.login(login);
        assertEquals("agent-jwt", res.getToken());
        assertEquals("Ravi Kumar", res.getFullName());
    }

    @Test
    void login_disabledUser_throwsForbidden() {
        AuthUser user = new AuthUser();
        user.setId(5L);
        user.setEmail("disabled@realestate.com");
        user.setPasswordHash("hashed");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(false);

        when(authUserRepository.findByEmail("disabled@realestate.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Pass@123", "hashed")).thenReturn(true);

        LoginRequest login = new LoginRequest();
        login.setEmail("disabled@realestate.com");
        login.setPassword("Pass@123");

        ApiException ex = assertThrows(ApiException.class, () -> authService.login(login));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
