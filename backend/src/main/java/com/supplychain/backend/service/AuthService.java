package com.supplychain.backend.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.supplychain.backend.domain.Role;
import com.supplychain.backend.domain.UserEntity;
import com.supplychain.backend.repository.UserRepository;
import com.supplychain.backend.security.JwtService;
import com.supplychain.backend.web.dto.AuthRequest;
import com.supplychain.backend.web.dto.AuthResponse;
import com.supplychain.backend.web.dto.RegisterRequest;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ResponseStatusException(BAD_REQUEST, "El correo ya esta en uso");
        }

        Role role = parseRoleOrDefault(request.role());
        UserEntity user = new UserEntity();
        user.setFullName(request.fullName());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        userRepository.save(user);

        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getFullName(), user.getRole().name(), jwtService.getExpirationInstant(token));
    }

    public AuthResponse login(AuthRequest request) {
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );
        UserEntity user = userRepository.findByEmailIgnoreCase(request.email())
            .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Credenciales invalidas"));
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getFullName(), user.getRole().name(), jwtService.getExpirationInstant(token));
    }

    private Role parseRoleOrDefault(String role) {
        if (role == null || role.isBlank()) {
            return Role.OPERATOR;
        }
        try {
            Role parsed = Role.valueOf(role.trim().toUpperCase());
            if (parsed == Role.ADMIN) {
                return Role.OPERATOR;
            }
            return parsed;
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(BAD_REQUEST, "Role invalido. Usa OPERATOR o ANALYST.");
        }
    }
}
