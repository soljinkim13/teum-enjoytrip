package com.teum.spring.service;

import com.teum.service.PreferenceService;
import com.teum.service.TripService;
import com.teum.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps user removal and related data cleanup in one transaction. */
@Service
public class AccountService {
    private final UserService users;
    private final TripService trips;
    private final PreferenceService preferences;
    public AccountService(UserService users,TripService trips,PreferenceService preferences) {
        this.users=users;this.trips=trips;this.preferences=preferences;
    }
    @Transactional
    public void deleteAccount(String id,String password) {
        users.delete(id,password);
        trips.deleteAll(id);
        preferences.delete(id);
    }
}
