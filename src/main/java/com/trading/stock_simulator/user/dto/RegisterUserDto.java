package com.trading.stock_simulator.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegisterUserDto {
    @NotBlank
    private String username;
    @NotBlank
    @Email
    @Size(min = 3, max = 45)
    private String email;
    @NotBlank
    @Size(min = 8, max = 80)
    private String password;
    @NotBlank
    @Size(min = 8, max = 80)
    private String secPassword;
}
