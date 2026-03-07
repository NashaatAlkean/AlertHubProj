package com.alerthub.email.provider;

public interface EmailProvider {

    void sendEmail(String to, String subject, String body);
}
