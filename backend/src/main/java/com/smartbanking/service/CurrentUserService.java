package com.smartbanking.service;

import com.smartbanking.entity.User;
import com.smartbanking.exception.UnauthorizedException;
import com.smartbanking.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new UnauthorizedException("User is not authenticated.");
        }
        if (auth.getDetails() instanceof Long) {
            return (Long) auth.getDetails();
        }
        return getCurrentUser().getId();
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new UnauthorizedException("User is not authenticated.");
        }
        String email = auth.getName();
        return userRepository.findByEmail(email.toLowerCase())
                .orElseGet(() -> userRepository.findByEmailIgnoreCase(email)
                        .orElseThrow(() -> new UnauthorizedException("Authenticated user not found.")));
    }
}
