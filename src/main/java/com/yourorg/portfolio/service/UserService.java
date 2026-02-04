package com.yourorg.portfolio.service;

import com.yourorg.portfolio.dto.UserDTO;
import com.yourorg.portfolio.exception.BadRequestException;
import com.yourorg.portfolio.exception.ResourceNotFoundException;
import com.yourorg.portfolio.model.BankAccount;
import com.yourorg.portfolio.model.Portfolio;
import com.yourorg.portfolio.model.User;
import com.yourorg.portfolio.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserDTO register(UserDTO dto) {
        if (dto.getEmail() == null || dto.getEmail().isBlank())
            throw new BadRequestException("Email is required");
        if (userRepository.existsByEmail(dto.getEmail().trim().toLowerCase()))
            throw new BadRequestException("Email already registered");
        User user = new User();
        user.setEmail(dto.getEmail().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword() != null ? dto.getPassword() : ""));
        user.setFirstName(dto.getFirstName() != null ? dto.getFirstName().trim() : "");
        user.setLastName(dto.getLastName() != null ? dto.getLastName().trim() : "");
        user = userRepository.save(user);
        BankAccount bank = new BankAccount();
        bank.setUser(user);
        bank.setAccountNumber("ACC-" + user.getId());
        bank.setBankName("Default Bank");
        bank.setBalance(java.math.BigDecimal.ZERO);
        user.setBankAccount(bank);
        Portfolio portfolio = new Portfolio();
        portfolio.setUser(user);
        portfolio.setName("My Portfolio");
        user.setPortfolio(portfolio);
        userRepository.save(user);
        log.info("User registered: {}", user.getEmail());
        return toDTO(user, false);
    }

    public UserDTO getById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        return toDTO(user, false);
    }

    public UserDTO getProfile(Long id) {
        return getById(id);
    }

    @Transactional
    public UserDTO update(Long id, UserDTO dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        if (dto.getFirstName() != null) user.setFirstName(dto.getFirstName().trim());
        if (dto.getLastName() != null) user.setLastName(dto.getLastName().trim());
        if (dto.getPassword() != null && !dto.getPassword().isBlank())
            user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user = userRepository.save(user);
        return toDTO(user, false);
    }

    /** Simple login: find by email and verify password. Returns user DTO or null. */
    public UserDTO login(String email, String password) {
        if (email == null || password == null) return null;
        User user = userRepository.findByEmail(email.trim().toLowerCase()).orElse(null);
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) return null;
        return toDTO(user, false);
    }

    private UserDTO toDTO(User u, boolean includePassword) {
        UserDTO d = new UserDTO();
        d.setId(u.getId());
        d.setEmail(u.getEmail());
        d.setFirstName(u.getFirstName());
        d.setLastName(u.getLastName());
        d.setCreatedAt(u.getCreatedAt());
        d.setUpdatedAt(u.getUpdatedAt());
        return d;
    }
}
