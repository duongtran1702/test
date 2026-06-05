package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.model.dto.request.DTORefreshToken;
import org.example.model.dto.request.UserLoginDTO;
import org.example.model.dto.request.UserRegisterDTO;
import org.example.exception.CustomException;
import org.example.model.dto.response.JwtResponse;
import org.example.model.entity.User;
import org.example.repository.UserRepository;
import org.example.security.jwt.JwtProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UserService {
    
    private final UserRepository userRepository;
    
    private final RoleService roleService;
    
    private final PasswordEncoder passwordEncoder;
    
    private final JwtProvider jwtProvider;

    public ResponseEntity<?> register(UserRegisterDTO userRegisterDTO) {
        User user = User
                .builder()
                .username(userRegisterDTO.getUsername())
                .password(passwordEncoder.encode(userRegisterDTO.getPassword()))
                .email(userRegisterDTO.getEmail())
                .phone(userRegisterDTO.getPhone())
                .createdAt(LocalDate.now())
                .role(roleService.findRoleByName("USER"))
                .build();
        return new ResponseEntity<>(userRepository.save(user), HttpStatus.CREATED);
    }

    public ResponseEntity<?> login(UserLoginDTO userLoginDTO) {
        User user = userRepository.findByUsername(userLoginDTO.getUsername()).orElse(null);
        if(user == null || !passwordEncoder.matches(userLoginDTO.getPassword(), user.getPassword())){
            return new ResponseEntity<>("Username or password is incorrect", HttpStatus.UNAUTHORIZED);
        }
        JwtResponse jwtResponse = JwtResponse
                .builder()
                .username(user.getUsername())
                .accessToken(jwtProvider.generateAccessToken(user))
                .refreshToken(jwtProvider.generateRefreshToken(user))
                .build();
        return new ResponseEntity<>(jwtResponse, HttpStatus.OK);
    }

    public ResponseEntity<?> refreshToken(DTORefreshToken dtoRefreshToken) {
        try {
            if (dtoRefreshToken == null || dtoRefreshToken.getRefreshToken() == null || dtoRefreshToken.getRefreshToken().trim().isEmpty()) {
                return new ResponseEntity<>("Refresh Token không được để trống", HttpStatus.BAD_REQUEST);
            }

            String token = dtoRefreshToken.getRefreshToken();
            jwtProvider.validateJwtToken(token);
            String username = jwtProvider.getUsernameFromToken(token);
            User user = userRepository.findByUsername(username).orElse(null);
            if (user == null) {
                return new ResponseEntity<>("Người dùng không tồn tại", HttpStatus.UNAUTHORIZED);
            }

            JwtResponse jwtResponse = JwtResponse
                    .builder()
                    .username(user.getUsername())
                    .accessToken(jwtProvider.generateAccessToken(user))
                    .refreshToken(jwtProvider.generateRefreshToken(user))
                    .build();
            return new ResponseEntity<>(jwtResponse, HttpStatus.OK);
        } catch (CustomException ex) {
            return new ResponseEntity<>(ex.getMessage(), HttpStatus.UNAUTHORIZED);
        } catch (Exception ex) {
            return new ResponseEntity<>("Token không hợp lệ hoặc đã hết hạn", HttpStatus.UNAUTHORIZED);
        }
    }

    public ResponseEntity<?> getProfile(){
        String username = Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication()).getName();
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return new ResponseEntity<>("Người dùng không tồn tại", HttpStatus.UNAUTHORIZED);
        }
        return new ResponseEntity<>(user, HttpStatus.OK);
    }
}
