package com.futshadow.api.user;

import com.futshadow.api.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(final UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User findByUid(final UUID uid) {
        return userRepository
                .findById(uid)
                .orElseThrow(ResourceNotFoundException::new);
    }
}
