package com.finflow.wallet.user;

import com.finflow.wallet.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Users", description = "User profile operations")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "Fetch the authenticated user's profile")
    public UserResponse me() {
        return userService.getResponse(SecurityUtils.currentUserId());
    }
}
