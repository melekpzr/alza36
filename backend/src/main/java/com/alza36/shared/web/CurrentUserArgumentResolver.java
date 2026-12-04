package com.alza36.shared.web;

import com.alza36.shared.error.UnauthenticatedException;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * The only place that reads the user from the request: "Authorization: Bearer {session token}".
 * The token is issued at sign-in ({@link SessionTokens}); controllers only see {@link CurrentUser}.
 */
class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    private static final String BEARER = "Bearer ";

    private final SessionTokens tokens;

    CurrentUserArgumentResolver(SessionTokens tokens) {
        this.tokens = tokens;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType() == CurrentUser.class;
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest request, WebDataBinderFactory binderFactory) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            throw new UnauthenticatedException();
        }
        return tokens.verify(header.substring(BEARER.length()).trim())
                .map(CurrentUser::new)
                .orElseThrow(UnauthenticatedException::new);
    }
}
