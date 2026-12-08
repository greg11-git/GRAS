package com.gras.grasbackend.service;

public interface RegistrationMailer {
    void sendCode(String email, String code);
}
