package com.alza36.model.user;

/** Tells the client which sign-in methods are enabled. */
public record AuthOptions(String googleClientId, boolean devLogin) {}
