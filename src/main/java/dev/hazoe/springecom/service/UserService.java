package dev.hazoe.springecom.service;


import dev.hazoe.springecom.model.Role;
import dev.hazoe.springecom.model.User;
import dev.hazoe.springecom.model.dto.UserRequest;
import dev.hazoe.springecom.model.dto.UserResponse;
import dev.hazoe.springecom.dao.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private UserRepo userRepo;
    private PasswordEncoder passwordEncoder;

    @Autowired
    public UserService(UserRepo userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse save(UserRequest user) {
        User newUser = new User();
        newUser.setUsername(user.username());
        newUser.setPassword(passwordEncoder.encode(user.password()));
        newUser.setRole(Role.USER);
        User savedUser = userRepo.save(newUser);
        return new UserResponse(savedUser.getUsername());
    }
}
