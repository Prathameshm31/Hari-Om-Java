package com.hariom.enterprise.security;

import com.hariom.enterprise.entity.User;
import com.hariom.enterprise.entity.UserStatus;
import com.hariom.enterprise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    @Transactional
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with email: " + email));

        return UserDetailsImpl.build(user);
    }

    @Transactional
    public void markUserOfflineByEmail(String email) {
        userRepository.findByEmail(email).ifPresent(user -> {
            user.setStatus(UserStatus.OFFLINE);
            user.setLastLogoutTime(LocalDateTime.now());
            userRepository.save(user);
        });
    }
}
