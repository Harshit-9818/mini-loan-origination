package com.newgen.lending.service;

import com.newgen.lending.dao.UserDao;
import com.newgen.lending.exception.AuthenticationException;
import com.newgen.lending.exception.ValidationException;
import com.newgen.lending.model.Role;
import com.newgen.lending.model.User;
import com.newgen.lending.util.DateTimeUtil;
import com.newgen.lending.util.PasswordUtil;

import java.util.List;
import java.util.Optional;

public class AuthService {
    private final UserDao userDao;
    private User currentUser;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public void seedDefaultUsersIfEmpty() {
        if (userDao.countUsers() > 0) {
            return;
        }
        createUserInternal("admin", "admin123", "System Administrator", Role.ADMIN, "ADM001");
        createUserInternal("officer", "officer123", "Loan Officer", Role.OFFICER, "OFF001");
        createUserInternal("reviewer", "reviewer123", "Underwriting Reviewer", Role.REVIEWER, "REV001");
        createUserInternal("approver", "approver123", "Credit Approver", Role.CREDIT_APPROVER, "CRD001");
        createUserInternal("disburser", "disburser123", "Disbursement Officer", Role.DISBURSER, "DIS001");
    }

    public User login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new AuthenticationException("Username and password are required.");
        }
        Optional<User> opt = userDao.findByUsername(username.trim());
        if (opt.isEmpty()) {
            throw new AuthenticationException("Invalid username or password.");
        }
        User user = opt.get();
        if (!user.isActive()) {
            throw new AuthenticationException("User account is inactive. Contact administrator.");
        }
        if (!PasswordUtil.verifyPassword(password, user.getSalt(), user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username or password.");
        }
        this.currentUser = user;
        return user;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean hasRole(Role... allowedRoles) {
        if (currentUser == null) return false;
        if (currentUser.getRole() == Role.ADMIN) return true;
        for (Role r : allowedRoles) {
            if (currentUser.getRole() == r) return true;
        }
        return false;
    }

    public User registerUser(String username, String password, String fullName, Role role, String userCode) {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            throw new AuthenticationException("Only ADMIN can register new users.");
        }
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username cannot be empty.");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Full name cannot be empty.");
        }
        if (userCode == null || userCode.isBlank()) {
            throw new ValidationException("User code cannot be empty.");
        }
        if (userDao.findByUsername(username.trim()).isPresent()) {
            throw new ValidationException("Username already exists: " + username);
        }
        return createUserInternal(username.trim(), password, fullName.trim(), role, userCode.trim().toUpperCase());
    }

    public List<User> listAllUsers() {
        return userDao.findAll();
    }

    private User createUserInternal(String username, String password, String fullName, Role role, String userCode) {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(password, salt);

        User u = new User();
        u.setUsername(username);
        u.setSalt(salt);
        u.setPasswordHash(hash);
        u.setFullName(fullName);
        u.setRole(role);
        u.setUserCode(userCode);
        u.setActive(true);
        u.setCreatedAt(DateTimeUtil.currentBusinessTimestamp());
        return userDao.insert(u);
    }
}
