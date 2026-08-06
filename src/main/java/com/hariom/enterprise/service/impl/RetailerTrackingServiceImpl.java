package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.entity.*;
import com.hariom.enterprise.repository.*;
import com.hariom.enterprise.service.RetailerTrackingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class RetailerTrackingServiceImpl implements RetailerTrackingService {

    @Autowired
    private RetailerRepository retailerRepository;

    @Autowired
    private RewardPointsRepository rewardPointsRepository;

    @Autowired
    private RetailerActivityRepository activityRepository;

    @Autowired
    private RetailerLoginHistoryRepository loginHistoryRepository;

    @Override
    @Transactional
    public Retailer ensureRetailerForUser(User user) {
        if (user.getRole() != Role.USER) {
            return null;
        }
        return retailerRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Retailer retailer = retailerRepository.save(Retailer.builder()
                            .user(user)
                            .tier(Tier.BRONZE)
                            .build());
                    rewardPointsRepository.save(RewardPoints.builder()
                            .retailer(retailer)
                            .currentBalance(0)
                            .lifetimeEarned(0)
                            .pointsRedeemed(0)
                            .build());
                    activityRepository.save(RetailerActivity.builder()
                            .retailer(retailer)
                            .activityType(ActivityType.REGISTERED)
                            .message("Retailer registered with Hari Om Enterprises.")
                            .build());
                    return retailer;
                });
    }

    @Override
    @Transactional
    public void recordLogin(User user, String ipAddress, String deviceInfo) {
        Retailer retailer = ensureRetailerForUser(user);
        if (retailer == null) {
            return;
        }
        loginHistoryRepository.save(RetailerLoginHistory.builder()
                .retailer(retailer)
                .loginTime(LocalDateTime.now())
                .ipAddress(ipAddress)
                .deviceInfo(deviceInfo)
                .build());
        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(ActivityType.LOGIN)
                .message("Retailer logged in.")
                .build());
    }

    @Override
    @Transactional
    public void recordLogout(User user) {
        Retailer retailer = retailerRepository.findByUserId(user.getId()).orElse(null);
        if (retailer == null) {
            return;
        }
        loginHistoryRepository.findTop50ByRetailerIdOrderByLoginTimeDesc(retailer.getId())
                .stream().findFirst()
                .ifPresent(h -> {
                    h.setLogoutTime(LocalDateTime.now());
                    loginHistoryRepository.save(h);
                });
        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(ActivityType.LOGOUT)
                .message("Retailer logged out.")
                .build());
    }

    @Override
    @Transactional
    public void recordHeartbeat(User user) {
        Retailer retailer = retailerRepository.findByUserId(user.getId()).orElse(null);
        if (retailer == null) {
            return;
        }
        Optional<RetailerLoginHistory> last = loginHistoryRepository
                .findTop50ByRetailerIdOrderByLoginTimeDesc(retailer.getId()).stream().findFirst();
        if (last.isPresent()) {
            RetailerLoginHistory login = last.get();
            if (login.getLogoutTime() == null && login.getLoginTime().plusMinutes(1).isBefore(LocalDateTime.now())) {
                return;
            }
            login.setLogoutTime(null);
            loginHistoryRepository.save(login);
        }
    }
}
