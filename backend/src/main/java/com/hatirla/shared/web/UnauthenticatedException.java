package com.hatirla.shared.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** İstekte geçerli bir kullanıcı kimliği yok. */
@ResponseStatus(HttpStatus.UNAUTHORIZED)
class UnauthenticatedException extends RuntimeException {

    UnauthenticatedException() {
        super("Giriş yapılmamış.");
    }
}
