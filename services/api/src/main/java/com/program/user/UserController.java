package com.program.user;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserHandler userHandler;

    public UserController(UserHandler userHandler) {
        this.userHandler = userHandler;
    }

    @PostMapping("/sign-in")
    public SignedIn signIn(Authentication authentication) {
        UserEntity user = userHandler.findOrCreate(authentication.getName());
        return new SignedIn(user.cognitoSub);
    }

    public record SignedIn(String name) {
    }
}
