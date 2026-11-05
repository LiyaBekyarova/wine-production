package com.winery.web;

import com.winery.model.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UserForm {

    @NotBlank(message = "Въведете потребителско име.")
    @Size(max = 50)
    private String username;

    @NotBlank(message = "Въведете име.")
    @Size(max = 100)
    private String fullName;

    @Size(min = 6, message = "Паролата трябва да е поне 6 символа.")
    private String password = "";

    @NotNull(message = "Изберете роля.")
    private Role role;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
