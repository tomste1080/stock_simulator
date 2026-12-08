package com.trading.stock_simulator.user;

import com.trading.stock_simulator.exception.NotMatchPasswordException;
import com.trading.stock_simulator.exception.EmailAlreadyExistException;
import com.trading.stock_simulator.exception.ResourceNotFoundException;
import com.trading.stock_simulator.exception.UsernameAlreadyExistException;
import com.trading.stock_simulator.user.dto.RegisterUserDto;
import com.trading.stock_simulator.user.dto.UserDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.user.starting-balance}")
    private BigDecimal cashBalance;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserDto registerUser(RegisterUserDto registerUserDto) {
        if (!registerUserDto.getPassword().equals(registerUserDto.getSecPassword())) {
            throw new NotMatchPasswordException("Passwords do not match");
        }
        if (userRepository.existsByUsername(registerUserDto.getUsername())) {
            throw new UsernameAlreadyExistException("User with username: " + registerUserDto.getUsername() + " already exists");
        }
        if (userRepository.existsByEmail(registerUserDto.getEmail())) {
            throw new EmailAlreadyExistException("User with email: " + registerUserDto.getEmail() + " already exists");
        }
        return createUser(registerUserDto);
    }

    private UserDto createUser(RegisterUserDto registerUserDto) {
        User user = new User();
        user.setUsername(registerUserDto.getUsername());
        user.setEmail(registerUserDto.getEmail());
        user.setPassword(passwordEncoder.encode(registerUserDto.getPassword()));
        user.setCashBalance(cashBalance);
        userRepository.save(user);
        return UserDtoMapper.toDto(user);
    }

    public List<UserDto> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(UserDtoMapper::toDto)
                .toList();
    }

    public UserDto getUserById(Long id) {
        return userRepository.findById(id)
                .map(UserDtoMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("User with ID: " + id + " not found"));
    }
}
