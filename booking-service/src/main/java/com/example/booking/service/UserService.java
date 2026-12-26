package com.example.booking.service;

import com.example.booking.dto.AuthRequest;
import com.example.booking.dto.RegisterRequest;
import com.example.booking.dto.TokenResponse;
import com.example.booking.dto.UserCreateRequest;
import com.example.booking.dto.UserResponse;
import com.example.booking.dto.UserUpdateRequest;
import com.example.booking.entity.BookingStatus;
import com.example.booking.entity.Role;
import com.example.booking.entity.User;
import com.example.booking.exception.ConflictException;
import com.example.booking.exception.NotFoundException;
import com.example.booking.repository.BookingRepository;
import com.example.booking.repository.UserRepository;
import com.example.booking.security.TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        User user = save(request.username(), request.password(), Role.USER);
        return tokenService.issue(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse authenticate(AuthRequest request) {
        User user = userRepository.findByUsername(request.username())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("Неверный логин или пароль"));
        return tokenService.issue(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll(Sort.by("id")).stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        Role role = request.role() != null ? request.role() : Role.USER;
        return UserResponse.from(save(request.username(), request.password(), role));
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = getUser(id);
        if (request.username() != null && !request.username().equals(user.getUsername())) {
            if (userRepository.existsByUsername(request.username())) {
                throw new ConflictException("Имя пользователя уже занято");
            }
            user.setUsername(request.username());
        }
        if (request.password() != null) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        if (request.role() != null) {
            user.setRole(request.role());
        }
        log.info("Обновлён пользователь id={}", id);
        return UserResponse.from(user);
    }

    /** Нельзя удалить пользователя с активными бронированиями: иначе номера останутся заблокированными. */
    @Transactional
    public void delete(Long id) {
        User user = getUser(id);
        if (bookingRepository.existsByUserIdAndStatusIn(id, EnumSet.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))) {
            throw new ConflictException("У пользователя есть активные бронирования — сначала отмените их");
        }
        bookingRepository.deleteByUserId(id);
        userRepository.delete(user);
        log.info("Удалён пользователь id={}", id);
    }

    private User save(String username, String rawPassword, Role role) {
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Имя пользователя уже занято");
        }
        User user = userRepository.save(new User(username, passwordEncoder.encode(rawPassword), role));
        log.info("Создан пользователь id={} с ролью {}", user.getId(), role);
        return user;
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь " + id + " не найден"));
    }
}