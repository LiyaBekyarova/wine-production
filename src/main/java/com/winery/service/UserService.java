package com.winery.service;

import java.util.List;

import com.winery.dto.UserRequestDto;
import com.winery.dto.UserResponseDto;

public interface UserService {

    List<UserResponseDto> getAllUsers();

    UserResponseDto createUser(UserRequestDto userRequestDto);
}
