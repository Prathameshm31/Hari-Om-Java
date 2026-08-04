package com.hariom.enterprise.scheduler;

import com.hariom.enterprise.entity.User;
import com.hariom.enterprise.entity.UserStatus;
import com.hariom.enterprise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class UserStatusScheduler {

    private static final int OFFLINE_THRESHOLD_MINUTES = 10;

    @Autowired
    private UserRepository userRepository;

    @Scheduled(fixedRate = 60000)
    public void markInactiveUsersOffline() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(OFFLINE_THRESHOLD_MINUTES);
        List<User> staleOnlineUsers = userRepository.findByStatusAndLastLoginTimeBefore(UserStatus.ONLINE, threshold);
        for (User user : staleOnlineUsers) {
            user.setStatus(UserStatus.OFFLINE);
            user.setLastLogoutTime(LocalDateTime.now());
            userRepository.save(user);
        }
        if (!staleOnlineUsers.isEmpty()) {
            System.out.println("[UserStatusScheduler] Marked " + staleOnlineUsers.size() + " user(s) OFFLINE (no heartbeat for > "
                    + OFFLINE_THRESHOLD_MINUTES + " minutes).");
        }
    }
}
