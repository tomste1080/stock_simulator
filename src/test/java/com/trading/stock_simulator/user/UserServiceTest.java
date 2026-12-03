package com.trading.stock_simulator.user;

import com.trading.stock_simulator.exception.EmailAlreadyExistException;
import com.trading.stock_simulator.exception.NotMatchPasswordException;
import com.trading.stock_simulator.exception.UsernameAlreadyExistException;
import com.trading.stock_simulator.user.dto.RegisterUserDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void passwordsShouldMatch() {
        RegisterUserDto registerUserDto = createRegisterUserDto("Tomek", "tomek@gmail.com", "admin123", "admin1234");

        assertThrows(NotMatchPasswordException.class, () -> userService.registerUser(registerUserDto));
        verify(userRepository, never()).save(any());
    }

    @Test
    void checkExistingByUsername() {
        RegisterUserDto registerUserDto = createRegisterUserDto("Tomek", "tomek@gmail.com", "admin123", "admin123");

        when(userRepository.existsByUsername("Tomek")).thenReturn(true);

        assertThrows(UsernameAlreadyExistException.class, () -> userService.registerUser(registerUserDto));
        verify(userRepository, never()).save(any());
    }

    @Test
    void checkExistingByEmail() {
        RegisterUserDto registerUserDto = createRegisterUserDto("Tomek", "tomek@gmail.com", "admin123", "admin123");

        when(userRepository.existsByEmail("tomek@gmail.com")).thenReturn(true);

        assertThrows(EmailAlreadyExistException.class, () -> userService.registerUser(registerUserDto));
        verify(userRepository, never()).save(any());
    }

    @Test
    void checkRegistrationCompatibility() {
        when(userRepository.existsByUsername("Tomek")).thenReturn(false);
        when(userRepository.existsByEmail("tomek@gmail.com")).thenReturn(false);
        when(passwordEncoder.encode("admin123")).thenReturn("hashed123");

        ReflectionTestUtils.setField(userService, "cashBalance", new BigDecimal("10000"));

        RegisterUserDto registerUserDto = createRegisterUserDto("Tomek", "tomek@gmail.com", "admin123", "admin123");

        userService.registerUser(registerUserDto);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User savedUser = captor.getValue();

        assertThat(savedUser.getUsername()).isEqualTo("Tomek");
        assertThat(savedUser.getEmail()).isEqualTo("tomek@gmail.com");
        assertThat(savedUser.getPassword()).isEqualTo("hashed123");
        assertThat(savedUser.getCashBalance()).isEqualByComparingTo("10000");
    }


    private RegisterUserDto createRegisterUserDto(String username, String email, String password, String secPassword) {
        RegisterUserDto registerUserDto = new RegisterUserDto();
        registerUserDto.setUsername(username);
        registerUserDto.setEmail(email);
        registerUserDto.setPassword(password);
        registerUserDto.setSecPassword(secPassword);
        return registerUserDto;
    }
}