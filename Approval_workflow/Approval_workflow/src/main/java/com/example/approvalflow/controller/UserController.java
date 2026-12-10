package com.example.approvalflow.controller;

import com.example.approvalflow.common.ApiResponse;
import com.example.approvalflow.dto.UserResponseDto;
import com.example.approvalflow.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<List<UserResponseDto>> findAll() {
        return ApiResponse.success("Users fetched", userService.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponseDto> findById(@PathVariable String id) {
        return ApiResponse.success("User fetched", userService.findById(id));
    }

    @PatchMapping("/{id}/active")
    public ApiResponse<UserResponseDto> setActive(
            @PathVariable String id,
            @RequestBody Map<String, Boolean> body) {
        Boolean active = body.get("active");
        if (active == null) {
            throw new com.example.approvalflow.exception.BadRequestException("active is required");
        }
        return ApiResponse.success("User active state updated", userService.setActive(id, active));
    }
}
