package com.winery.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.winery.service.UserService;
import com.winery.service.WarehouseService;

@Component
public class DataInitializer implements ApplicationRunner {

    private final UserService userService;
    private final WarehouseService warehouseService;
    private final String username;
    private final String password;

    public DataInitializer(UserService userService, WarehouseService warehouseService,
            @Value("${app.admin.username}") String username,
            @Value("${app.admin.password}") String password) {
        this.userService = userService;
        this.warehouseService = warehouseService;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        userService.ensureAdminExists(username, password);
        warehouseService.ensureBottleTypesExist();
    }
}
