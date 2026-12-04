package com.alza36.api.credit;

import com.alza36.model.credit.CreditBalance;
import com.alza36.service.credit.CreditService;
import com.alza36.shared.web.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's AI credits for this month. */
@RestController
@RequestMapping("/api/credits")
class CreditController {

    private final CreditService credits;

    CreditController(CreditService credits) {
        this.credits = credits;
    }

    @GetMapping
    CreditBalance balance(CurrentUser user) {
        return credits.balance(user.id());
    }
}
