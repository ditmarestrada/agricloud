package es.upv.ditmar.agricloud.auth.service;

import es.upv.ditmar.agricloud.auth.config.JwtConfig;
import es.upv.ditmar.agricloud.auth.dto.*;
import es.upv.ditmar.agricloud.auth.model.Role;
import es.upv.ditmar.agricloud.auth.model.Tenant;
import es.upv.ditmar.agricloud.auth.model.User;
import es.upv.ditmar.agricloud.auth.repository.TenantRepository;
import es.upv.ditmar.agricloud.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtConfig jwtConfig;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email ya registrado: " + request.getEmail());
        }

        // Crear tenant
        Tenant tenant = Tenant.builder()
                .nombre(request.getNombreExplotacion())
                .build();
        tenantRepository.save(tenant);

        // Crear usuario asociado al tenant
        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .nombre(request.getNombre())
                .apellidos(request.getApellidos())
                .rol(Role.AGRICULTOR)
                .tenantId(tenant.getId())
                .activo(true)
                .build();
        userRepository.save(user);

        return toUserResponse(user);
    }

    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Credenciales incorrectas"));

        if (!user.getActivo()) {
            throw new BadCredentialsException("Cuenta desactivada");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Credenciales incorrectas");
        }

        String token = jwtService.generateToken(user);

        return TokenResponse.builder()
                .token(token)
                .tipo("Bearer")
                .expiresIn(jwtConfig.getExpirationMs())
                .tenantId(user.getTenantId())
                .rol(user.getRol().name())
                .nombre(user.getNombre())
                .build();
    }

    public UserResponse getMe(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        return toUserResponse(user);
    }

    @Transactional
    public UserResponse updateMe(String userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        user.setNombre(request.getNombre());
        user.setApellidos(request.getApellidos());
        userRepository.save(user);

        return toUserResponse(user);
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .nombre(user.getNombre())
                .apellidos(user.getApellidos())
                .rol(user.getRol())
                .tenantId(user.getTenantId())
                .createdAt(user.getCreatedAt())
                .build();
    }
}