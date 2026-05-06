package com.shema.supplier_management_module_assessment.service;

import com.shema.supplier_management_module_assessment.dtos.AuthDto;
import com.shema.supplier_management_module_assessment.entity.Role;
import com.shema.supplier_management_module_assessment.entity.User;
import com.shema.supplier_management_module_assessment.exception.UserEmailAlreadyExistsException;
import com.shema.supplier_management_module_assessment.exception.UsernameAlreadyExistsException;
import com.shema.supplier_management_module_assessment.repository.UserRepository;
import com.shema.supplier_management_module_assessment.security.JwtUtil;
import com.shema.supplier_management_module_assessment.services.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthServiceImpl authService;

    private AuthDto.RegisterRequest registerRequest;
    private AuthDto.LoginRequest loginRequest;
    private User user;

    @BeforeEach
    void setUp() {
        registerRequest = new AuthDto.RegisterRequest();
        registerRequest.setUsername("johndoe");
        registerRequest.setEmail("john@example.com");
        registerRequest.setPassword("password123");

        loginRequest = new AuthDto.LoginRequest();
        loginRequest.setUsername("johndoe");
        loginRequest.setPassword("password123");

        user = User.builder()
                .id(1L)
                .username("johndoe")
                .email("john@example.com")
                .password("hashed")
                .role(Role.ROLE_USER)
                .build();
    }

    @Test
    void register_success_defaultsToRoleUser() {
        when(userRepository.existsByUsername("johndoe")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(jwtUtil.generateToken(any())).thenReturn("jwt-token");
        when(jwtUtil.getExpirationMs()).thenReturn(86400000L);

        AuthDto.AuthResponse response = authService.register(registerRequest);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUsername()).isEqualTo("johndoe");
        assertThat(response.getRole()).isEqualTo("ROLE_USER");
    }

    @Test
    void register_usernameAlreadyExists_throwsException() {
        when(userRepository.existsByUsername("johndoe")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(UsernameAlreadyExistsException.class)
                .hasMessageContaining("johndoe");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_emailAlreadyExists_throwsException() {
        when(userRepository.existsByUsername("johndoe")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(UserEmailAlreadyExistsException.class)
                .hasMessageContaining("john@example.com");
    }

    @Test
    void register_withExplicitAdminRole_savesAdminRole() {
        registerRequest.setRole(Role.ROLE_ADMIN);
        User adminUser = User.builder()
                .id(2L).username("johndoe").email("john@example.com")
                .password("hashed").role(Role.ROLE_ADMIN).build();

        when(userRepository.existsByUsername("johndoe")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(adminUser);
        when(jwtUtil.generateToken(any())).thenReturn("jwt-token");
        when(jwtUtil.getExpirationMs()).thenReturn(86400000L);

        AuthDto.AuthResponse response = authService.register(registerRequest);

        assertThat(response.getRole()).isEqualTo("ROLE_ADMIN");
    }

    @Test
    void login_success() {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(user);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(jwtUtil.generateToken(user)).thenReturn("jwt-token");
        when(jwtUtil.getExpirationMs()).thenReturn(86400000L);

        AuthDto.AuthResponse response = authService.login(loginRequest);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUsername()).isEqualTo("johndoe");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
    }

    @Test
    void login_invalidCredentials_throwsException() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(BadCredentialsException.class);
    }
}