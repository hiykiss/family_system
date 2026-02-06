package com.family.resource.service;

import com.family.resource.entity.User;
import com.family.resource.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    public User getUserByUsername(String username) {
        Optional<User> user = userRepository.findByUsername(username);
        return user.orElse(null);
    }

    public User getUserById(Integer id) {
        if (id == null) {
            return null; 
        }
        Optional<User> user = userRepository.findById(id);
        return user.orElse(null);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> getAllUsersExceptCurrent(String currentUsername) {
        return userRepository.findByUsernameNot(currentUsername);
    }

    public User changePassword(String username, String oldPassword, String newPassword) {
        Optional<User> user = userRepository.findByUsernameAndPassword(username, oldPassword);
        if (user.isPresent()) {
            User u = user.get();
            u.setPassword(newPassword);
            return userRepository.save(u);
        }
        throw new RuntimeException("原始密码错误");
    }

    public boolean validateUser(String username, String password) {
        Optional<User> user = userRepository.findByUsernameAndPassword(username, password);
        return user.isPresent();
    }

    public User createUser(User user) {
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }
        return userRepository.save(user);
    }
}