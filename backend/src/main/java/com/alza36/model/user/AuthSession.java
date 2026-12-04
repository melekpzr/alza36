package com.alza36.model.user;

/** Sign-in result: the client stores the token and sends it with every request as "Authorization: Bearer". */
public record AuthSession(String token, Account account) {}
