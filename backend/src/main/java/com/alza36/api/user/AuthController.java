package com.alza36.api.user;

import com.alza36.model.user.Account;
import com.alza36.model.user.AuthOptions;
import com.alza36.model.user.AuthSession;
import com.alza36.service.user.AuthService;
import com.alza36.shared.web.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints the sign-in screen talks to. These are the only ones callable without a session. */
@RestController
@RequestMapping("/api")
class AuthController {

    private static final int MAX_CREDENTIAL_LENGTH = 4096;
    private static final int MAX_TIME_ZONE_LENGTH = 64;
    private static final int MAX_EMAIL_LENGTH = 320;

    record GoogleRequest(@NotBlank @Size(max = MAX_CREDENTIAL_LENGTH) String credential,
                         @Size(max = MAX_TIME_ZONE_LENGTH) String timeZone) {}

    record DevRequest(@NotBlank @Email @Size(max = MAX_EMAIL_LENGTH) String email,
                      @Size(max = MAX_TIME_ZONE_LENGTH) String timeZone) {}

    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/auth/options")
    AuthOptions options() {
        return auth.options();
    }

    @PostMapping("/auth/google")
    AuthSession google(@Valid @RequestBody GoogleRequest request) {
        return auth.signInWithGoogle(request.credential(), request.timeZone());
    }

    @PostMapping("/auth/dev")
    AuthSession dev(@Valid @RequestBody DevRequest request) {
        return auth.signInForDevelopment(request.email(), request.timeZone());
    }

    @GetMapping("/me")
    Account me(CurrentUser user) {
        return auth.account(user.id());
    }
}
