package com.winery.web;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.winery.model.Role;
import com.winery.service.UserService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @ModelAttribute("roles")
    List<Role> roles() {
        return List.of(Role.OPERATOR, Role.WAREHOUSE_KEEPER);
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("userForm", new UserForm());
        model.addAttribute("users", userService.findAll());
        return "admin/users";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("userForm") UserForm form, BindingResult result, Model model) {
        if (!result.hasErrors()) {
            try {
                userService.createStaff(form.getUsername(), form.getPassword(), form.getFullName(), form.getRole());
                return "redirect:/admin/users";
            } catch (IllegalArgumentException e) {
                result.rejectValue("username", "taken", e.getMessage());
            }
        }
        model.addAttribute("users", userService.findAll());
        return "admin/users";
    }
}
