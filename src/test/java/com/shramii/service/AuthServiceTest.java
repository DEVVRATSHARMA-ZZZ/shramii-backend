
package com.shramii.service;

import com.shramii.dto.request.LoginRequest;
import com.shramii.dto.response.AuthResponse;
import com.shramii.entity.User;
import com.shramii.enums.Role;
import com.shramii.repository.UserRepository;
import com.shramii.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setName("Test Customer");
        user.setEmail("customer@test.com");
        user.setPassword("encodedPassword");
        user.setRole(Role.CUSTOMER);
    }

    @Test
    void loginShouldSucceedWithCorrectCredentials() {

        LoginRequest request = new LoginRequest();
        request.setEmail("customer@test.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("customer@test.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("password123", "encodedPassword"))
                .thenReturn(true);

        when(jwtService.generateToken("customer@test.com"))
                .thenReturn("test-jwt-token");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("customer@test.com", response.getEmail());
        assertEquals("CUSTOMER", response.getRole());
        assertEquals("test-jwt-token", response.getToken());

        verify(jwtService).generateToken("customer@test.com");
    }

    @Test
    void loginShouldFailWithWrongPassword() {

        LoginRequest request = new LoginRequest();
        request.setEmail("customer@test.com");
        request.setPassword("wrongPassword");

        when(userRepository.findByEmail("customer@test.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("wrongPassword", "encodedPassword"))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        assertEquals(401, exception.getStatusCode().value());

        verify(jwtService, never()).generateToken(anyString());
    }

    @Test
    void loginShouldFailWhenEmailDoesNotExist() {

        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@test.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("unknown@test.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request)
        );

        assertEquals(401, exception.getStatusCode().value());

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(anyString());
    }
}
