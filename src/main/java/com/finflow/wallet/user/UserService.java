package com.finflow.wallet.user;

import com.finflow.wallet.common.error.ApiException;
import com.finflow.wallet.common.error.ErrorCode;
import com.finflow.wallet.wallet.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final WalletService walletService;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Value("${finflow.wallet.default-currency:INR}")
    private String defaultCurrency;

    /**
     * Registers a new user and provisions their wallet in a single transaction.
     * If wallet creation fails the user insert rolls back too.
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw ApiException.of(ErrorCode.EMAIL_ALREADY_USED);
        }
        if (userRepository.existsByPhone(request.phone())) {
            throw ApiException.of(ErrorCode.PHONE_ALREADY_USED);
        }

        User user = User.builder()
                .email(request.email().toLowerCase())
                .phone(request.phone())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(Role.USER)
                .kycStatus(KycStatus.PENDING)
                .enabled(true)
                .build();

        User saved = userRepository.save(user);
        walletService.createForUser(saved.getId(), defaultCurrency);
        log.info("Registered user {} with wallet currency {}", saved.getId(), defaultCurrency);
        return userMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public User getById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.of(ErrorCode.USER_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public UserResponse getResponse(UUID id) {
        return userMapper.toResponse(getById(id));
    }
}
