package com.shema.supplier_management_module_assessment.services;

import com.shema.supplier_management_module_assessment.dtos.AuthDto;
import com.shema.supplier_management_module_assessment.entity.Role;
import com.shema.supplier_management_module_assessment.entity.User;
import com.shema.supplier_management_module_assessment.exception.UserEmailAlreadyExistsException;
import com.shema.supplier_management_module_assessment.exception.UsernameAlreadyExistsException;
import com.shema.supplier_management_module_assessment.repository.UserRepository;
import com.shema.supplier_management_module_assessment.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthServiceImpl(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           JwtUtil jwtUtil,
                           AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
    }

    @Override
    public AuthDto.AuthResponse register(AuthDto.RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UsernameAlreadyExistsException(request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserEmailAlreadyExistsException(request.getEmail());
        }

        Role role = (request.getRole() != null) ? request.getRole() : Role.ROLE_USER;

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .build();

        userRepository.save(user);

        String token = jwtUtil.generateToken(user);
        return new AuthDto.AuthResponse(token, user.getUsername(), user.getRole().name(), jwtUtil.getExpirationMs());
    }

    @Override
    public AuthDto.AuthResponse login(AuthDto.LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        User user = (User) authentication.getPrincipal();
        String token = jwtUtil.generateToken(user);
        return new AuthDto.AuthResponse(token, user.getUsername(), user.getRole().name(), jwtUtil.getExpirationMs());
    }
}