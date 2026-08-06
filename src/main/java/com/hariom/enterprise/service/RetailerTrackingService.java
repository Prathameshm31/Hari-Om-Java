package com.hariom.enterprise.service;

import com.hariom.enterprise.entity.Retailer;
import com.hariom.enterprise.entity.User;

public interface RetailerTrackingService {
    Retailer ensureRetailerForUser(User user);

    void recordLogin(User user, String ipAddress, String deviceInfo);

    void recordLogout(User user);

    void recordHeartbeat(User user);
}
