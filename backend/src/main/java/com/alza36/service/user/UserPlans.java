package com.alza36.service.user;

import com.alza36.service.user.internal.AccountRepository;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Which plan a user is on. Every account starts on the free plan; a subscription will move it to another one. */
@Service
public class UserPlans {

    private final AccountRepository accounts;

    UserPlans(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public String planOf(UUID userId) {
        return accounts.plan(userId).orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND, userId));
    }
}
