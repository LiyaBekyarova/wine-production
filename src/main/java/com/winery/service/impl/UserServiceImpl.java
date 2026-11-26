package com.winery.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.dto.UserRequestDto;
import com.winery.dto.UserResponseDto;
import com.winery.entity.Role;
import com.winery.entity.User;
import com.winery.exception.WineryApiException;
import com.winery.repository.RoleRepository;
import com.winery.repository.UserRepository;
import com.winery.service.UserService;

import lombok.extern.log4j.Log4j2;

@Service
@Transactional
@Log4j2
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final ModelMapper modelMapper;

    public UserServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
            PasswordEncoder passwordEncoder, ModelMapper modelMapper) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.modelMapper = modelMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getAllUsers() {
        return userRepository.findAll(Sort.by("username"))
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    public UserResponseDto createUser(UserRequestDto userRequestDto) {
        if (userRepository.existsByUsername(userRequestDto.getUsername())) {
            throw new WineryApiException("Потребителското име вече е заето.");
        }
        if (userRepository.existsByEmail(userRequestDto.getEmail())) {
            throw new WineryApiException("Вече има потребител с този имейл.");
        }
        String roleName = "ROLE_" + userRequestDto.getRole();
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new WineryApiException("Няма такава роля."));

        User user = modelMapper.map(userRequestDto, User.class);
        user.setId(null);
        user.setPassword(passwordEncoder.encode(userRequestDto.getPassword()));
        Set<Role> roles = new HashSet<>();
        roles.add(role);
        user.setRoles(roles);

        User savedUser = userRepository.save(user);
        log.info("Created user '{}' with role {}", savedUser.getUsername(), roleName);
        return toResponseDto(savedUser);
    }

    private UserResponseDto toResponseDto(User user) {
        UserResponseDto responseDto = modelMapper.map(user, UserResponseDto.class);
        responseDto.setRoleNames(user.getRoles().stream().map(Role::getName).sorted().toList());
        return responseDto;
    }
}
