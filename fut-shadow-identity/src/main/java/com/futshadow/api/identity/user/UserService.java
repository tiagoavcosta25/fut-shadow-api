package com.futshadow.api.identity.user;

import com.futshadow.api.identity.user.exception.UserNotFoundException;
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
                .orElseThrow(UserNotFoundException::new);
    }

    public boolean existsByUid(final UUID uid) {
        return userRepository.existsById(uid);
    }
}
