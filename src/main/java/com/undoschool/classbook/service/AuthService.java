package com.undoschool.classbook.service;

import com.undoschool.classbook.dto.request.LoginRequest;
import com.undoschool.classbook.dto.request.RegisterRequest;
import com.undoschool.classbook.dto.response.AuthResponse;
import com.undoschool.classbook.entity.Role;
import com.undoschool.classbook.entity.User;
import com.undoschool.classbook.exception.ConflictException;
import com.undoschool.classbook.exception.NotFoundException;
import com.undoschool.classbook.repository.UserRepository;
import com.undoschool.classbook.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authManager;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new ConflictException("Email already registered: " + req.getEmail());
        }

        Role role = Role.valueOf(req.getRole());

        if (role == Role.PARENT) {
            if (req.getTimezone() == null || req.getTimezone().isBlank()) {
                throw new IllegalArgumentException("timezone is required for parents (e.g. 'America/New_York')");
            }
            try {
                ZoneId.of(req.getTimezone());
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid timezone: '" + req.getTimezone() + "'. Use IANA format (e.g. 'Asia/Kolkata')");
            }
        }

        User user = User.builder()
                .name(req.getName())
                .email(req.getEmail())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .role(role)
                .timezone(role == Role.PARENT ? req.getTimezone() : null)
                .build();

        userRepository.save(user);
        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest req) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword()));
        User user = userRepository.findByEmail(req.getEmail())
                .orElseThrow(() -> new NotFoundException("User not found"));
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtUtil.generate(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getRole().name(), user.getEmail(), user.getName());
    }
}
