package com.winery.service;

import com.winery.dto.AuthResponse;
import com.winery.dto.LoginDto;

public interface AuthService {

    AuthResponse login(LoginDto loginDto);
}
