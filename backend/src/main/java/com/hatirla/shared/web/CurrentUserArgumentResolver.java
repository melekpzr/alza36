package com.hatirla.shared.web;

import org.springframework.core.MethodParameter;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;

import java.util.UUID;

/**
 * Kullanıcı kimliğini istekten çıkaran tek yer.
 *
 * <p>GEÇİCİ: Şimdilik X-User-Id başlığı. Google ile giriş geldiğinde yalnızca bu sınıf
 * değişecek (doğrulanmış token'dan kimlik); controller'lara dokunulmayacak.
 */
class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    static final String HEADER = "X-User-Id";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType() == CurrentUser.class;
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, Object mavContainer,
                                  NativeWebRequest request, Object binderFactory) {
        String header = request.getHeader(HEADER);
        if (header == null || header.isBlank()) {
            throw new UnauthenticatedException();
        }
        try {
            return new CurrentUser(UUID.fromString(header.trim()));
        } catch (IllegalArgumentException e) {
            throw new UnauthenticatedException();
        }
    }
}
