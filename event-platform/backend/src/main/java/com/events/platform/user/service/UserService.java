package com.events.platform.user.service;

import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.user.dto.UpdateProfileRequest;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", email));
    }

    @Transactional(readOnly = true)
    public Page<User> list(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<User> listByOrganization(Long orgId, Pageable pageable) {
        return userRepository.findByOrganizationId(orgId, pageable);
    }

    @Transactional
    public User updateProfile(Long userId, UpdateProfileRequest req) {
        User user = getById(userId);
        if (req.firstName() != null) user.setFirstName(req.firstName());
        if (req.lastName() != null) user.setLastName(req.lastName());
        if (req.phone() != null) user.setPhone(req.phone());
        if (req.avatarUrl() != null) user.setAvatarUrl(req.avatarUrl());
        if (req.bio() != null) user.setBio(req.bio());
        log.info("Profile updated for user id={}", userId);
        return user;
    }

    @Transactional
    public void disableUser(Long userId) {
        User user = getById(userId);
        user.setEnabled(false);
        log.info("User disabled id={}", userId);
    }

    @Transactional
    public void enableUser(Long userId) {
        User user = getById(userId);
        user.setEnabled(true);
        log.info("User enabled id={}", userId);
    }
}
