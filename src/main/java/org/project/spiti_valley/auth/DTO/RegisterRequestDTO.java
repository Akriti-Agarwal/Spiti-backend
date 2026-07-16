package org.project.spiti_valley.auth.DTO;

import jakarta.validation.constraints.*;

public class RegisterRequestDTO {
    @NotBlank
    private String name;
    @NotBlank()
    @Email(message="email should be valid")
    private String email;
    @NotBlank
    @Size(min=8,message="password cannot be less than 8 characters")
    private String password;
    @NotBlank
    @Pattern(regexp = "\\d+", message = "Only digits are allowed")
    private String phoneNumber;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
}
