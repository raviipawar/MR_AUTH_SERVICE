package com.mrt.authservice.service;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mrt.authservice.dto.LoginRequest;
import com.mrt.authservice.dto.LoginResponse;
import com.mrt.authservice.dto.RegisterRequest;
import com.mrt.authservice.dto.TokenRefreshResponse;
import com.mrt.authservice.dto.UserProfileRequest;
import com.mrt.authservice.entity.Address;
import com.mrt.authservice.entity.AuthUser;
import com.mrt.authservice.entity.RefreshToken;
import com.mrt.authservice.entity.Role;
import com.mrt.authservice.repository.AuthUserRepository;
import com.mrt.authservice.repository.RefreshTokenRepository;
import com.mrt.authservice.repository.RoleRepository;

import jakarta.transaction.Transactional;

@Service
public class AuthService {
	
	@Autowired
	private RestTemplate restTemplate; // You can use WebClient too

	@Value("${userservice.base-url}")
	private String userServiceUrl;

    private final AuthUserRepository authUserRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    

    public AuthService(AuthUserRepository authUserRepository, RoleRepository roleRepository,
                       RefreshTokenRepository refreshTokenRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.authUserRepository = authUserRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public String register(RegisterRequest request) {
        if (authUserRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already taken");
        }
        if (authUserRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already used");
        }

        Optional<Role> optionalRole = roleRepository.findById(request.getRoleId());
        if (optionalRole.isEmpty()) {
            throw new RuntimeException("Invalid role ID");
        }

        AuthUser user = new AuthUser();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(optionalRole.get());
        user.setIsActive(true);
        user.setCreatedAt(LocalDateTime.now());
        user.setContactNo(request.getContactNo());
        user.setRegion(request.getRegion());

        authUserRepository.save(user);
        System.out.println("user in auth "+user.toString());
        syncUserProfile(user);
        return "User registered successfully";
    }

    private void syncUserProfile(AuthUser savedUser) {
    	Address defaultAddress = new Address();
        defaultAddress.setId(1L);   
        UserProfileRequest request = new UserProfileRequest(
            savedUser.getId(),
            savedUser.getUsername(),
            savedUser.getEmail(),
            savedUser.getRole().getId(),
            savedUser.getContactNo(),
            savedUser.getRegion()
        
        );
        try {
			System.out.println("Sync payload: " +
				    new ObjectMapper().writeValueAsString(request));
		} catch (JsonProcessingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
        try {
        	 String userServiceUrl = "http://localhost:8081";
            ResponseEntity<String> response = restTemplate.postForEntity(
                userServiceUrl + "/api/users/sync-profile",
                request,
                String.class
            );

            if (!response.getStatusCode().is2xxSuccessful()) {
            	System.out.println("Failed to sync profile with UserService: {}");
            }
        } catch (Exception e) {
        	 e.printStackTrace(); 
        	System.out.println("Error syncing profile to UserService");
        }
    }

	@Transactional
    public LoginResponse login(LoginRequest request) {
        AuthUser authUser = authUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("Invalid username or password"));

        if (!passwordEncoder.matches(request.getPassword(), authUser.getPasswordHash())) {
            throw new RuntimeException("Invalid username or password");
        }

        if (Boolean.TRUE.equals(authUser.getPasswordResetRequired())) {
            return new LoginResponse(null, null, authUser.getUsername(), "RESET_REQUIRED");
        }

        refreshTokenRepository.findByAuthUser_Id(authUser.getId()).ifPresent(token -> {
            refreshTokenRepository.delete(token);
            refreshTokenRepository.flush();
        });

        String accessToken = jwtUtil.generateAccessToken(authUser);
        String refreshToken = jwtUtil.generateRefreshToken(authUser);

        RefreshToken token = new RefreshToken();
        token.setToken(refreshToken);
        token.setAuthUser(authUser);
        token.setCreatedAt(LocalDateTime.now());
        token.setExpiryDate(LocalDateTime.now().plusDays(7));
        token.setRevoked(false);
        refreshTokenRepository.save(token);

        return new LoginResponse(accessToken, refreshToken, authUser.getUsername(), "LOGIN_SUCCESS");
    }

    public TokenRefreshResponse refreshToken(String refreshToken) {
        RefreshToken token = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new RuntimeException("Invalid refresh token"));

        if (token.isRevoked() || token.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Refresh token expired or revoked");
        }

        AuthUser user = token.getAuthUser();
        String newAccessToken = jwtUtil.generateAccessToken(user);

        return new TokenRefreshResponse(newAccessToken);
    }

    public void logout(String refreshToken) {
        RefreshToken token = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new RuntimeException("Token not found"));

        token.setRevoked(true);
        refreshTokenRepository.save(token);
    }

    public void changePassword(String username, String oldPassword, String newPassword) {
        AuthUser user = authUserRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new RuntimeException("Old password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordResetRequired(false);
        authUserRepository.save(user);
    }
}
