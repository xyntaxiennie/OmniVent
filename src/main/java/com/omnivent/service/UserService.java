package com.omnivent.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.omnivent.dto.ProfileForm;
import com.omnivent.dto.RegistrationForm;
import com.omnivent.exception.BusinessRuleException;
import com.omnivent.exception.ResourceNotFoundException;
import com.omnivent.model.Role;
import com.omnivent.model.User;
import com.omnivent.repository.UserRepository;

/** Registration, profile updates and password hashing. */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Creates a CUSTOMER account. The role is always forced to CUSTOMER here. */
    @Transactional
    public User registerCustomer(RegistrationForm form) {
        String email = form.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("That email is already registered. Try logging in instead.");
        }
        User user = new User();
        user.setFullName(form.getFullName().trim());
        user.setEmail(email);
        user.setContactNumber(form.getContactNumber().trim());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRole(Role.CUSTOMER);
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Two people registering the same email at the same moment: the UNIQUE key catches it.
            throw new BusinessRuleException("That email is already registered. Try logging in instead.");
        }
    }

    /** Used by DataInitializer. Returns true when a new account was created. */
    @Transactional
    public boolean createOrganizerIfMissing(String name, String email, String rawPassword, String contact) {
        if (userRepository.existsByEmailIgnoreCase(email)) { return false; }
        User user = new User();
        user.setFullName(name);
        user.setEmail(email.trim().toLowerCase());
        user.setContactNumber(contact);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(Role.ORGANIZER);
        userRepository.save(user);
        return true;
    }

    @Transactional(readOnly = true)
    public User getById(Integer id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Account not found."));
    }

    /** Updates name and contact number; changes the password only when a new one is given. */
    @Transactional
    public User updateProfile(Integer userId, ProfileForm form) {
        User user = getById(userId);
        user.setFullName(form.getFullName().trim());
        user.setContactNumber(form.getContactNumber().trim());

        String newPassword = form.getNewPassword();
        if (newPassword != null && !newPassword.isBlank()) {
            String current = form.getCurrentPassword();
            if (current == null || !passwordEncoder.matches(current, user.getPassword())) {
                throw new BusinessRuleException("Your current password is incorrect.");
            }
            user.setPassword(passwordEncoder.encode(newPassword));
        }
        return userRepository.save(user);
    }
}
