package com.freshcart.user.service;

import com.freshcart.user.dto.AuthResponse;
import com.freshcart.user.dto.LoginRequest;
import com.freshcart.user.dto.RegisterRequest;
import com.freshcart.user.model.Role;
import com.freshcart.user.model.User;
import com.freshcart.user.repository.UserRepository;
import com.freshcart.user.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** Public registration always creates a CUSTOMER. Admins are seeded (see DataInitializer). */
    public AuthResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User u = new User();
        u.setFullName(r.fullName());
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(r.password()));
        u.setRole(Role.CUSTOMER);
        u.setPhone(r.phone());
        u.setAddress(r.address());
        return toResponse(userRepository.save(u));
    }

    public AuthResponse login(LoginRequest r) {
        User u = userRepository.findByEmail(r.email().trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(r.password(), u.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return toResponse(u);
    }

    private AuthResponse toResponse(User u) {
        String token = jwtService.generateToken(u.getId(), u.getEmail(), u.getRole().name());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), u.getId(), u.getEmail(), u.getRole().name());
    }
}
