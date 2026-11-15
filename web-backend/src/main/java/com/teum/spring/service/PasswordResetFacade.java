package com.teum.spring.service;

import com.teum.service.PasswordResetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetFacade {
    private final PasswordResetService reset;
    public PasswordResetFacade(PasswordResetService reset) { this.reset=reset; }
    @Transactional
    public void confirm(String token,String newPassword) { reset.confirm(token,newPassword); }
}
