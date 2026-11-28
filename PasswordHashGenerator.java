package com.ors;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashGenerator {

    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String password = System.console() != null
                ? new String(System.console().readPassword("Enter new student password: "))
                : "ChangeThisPassword123!";

        System.out.println("BCrypt hash:");
        System.out.println(encoder.encode(password));
    }
}