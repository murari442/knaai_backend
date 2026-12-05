package com.knaai.config;

import com.knaai.entity.Salon;
import com.knaai.entity.User;
import com.knaai.repository.SalonRepository;
import com.knaai.repository.UserRepository;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("!prod")
public class DemoAccountSeeder implements CommandLineRunner {
    public static final String USER_EMAIL = "user@knaai.test";
    public static final String SALON_EMAIL = "salon@knaai.test";
    private static final String PASSWORD = "password";

    private final UserRepository users;
    private final SalonRepository salons;
    private final PasswordEncoder passwordEncoder;

    public DemoAccountSeeder(UserRepository users, SalonRepository salons, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.salons = salons;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        users.findByEmailId(USER_EMAIL).orElseGet(() -> {
            User user = new User();
            user.setName("Test User");
            user.setPhoneNumber("9999999999");
            user.setEmailId(USER_EMAIL);
            user.setPassword(passwordEncoder.encode(PASSWORD));
            return users.save(user);
        });

        Salon salon = salons.findByEmailId(SALON_EMAIL).orElseGet(() -> {
            Salon newSalon = new Salon();
            newSalon.setName("Test Salon");
            newSalon.setPhoneNumber("8888888888");
            newSalon.setEmailId(SALON_EMAIL);
            newSalon.setChairs(2);
            newSalon.setPassword(passwordEncoder.encode(PASSWORD));
            return newSalon;
        });
        salon.setAddress("Test Salon, Bengaluru");
        salon.setLatitude(new BigDecimal("12.9400000"));
        salon.setLongitude(new BigDecimal("77.6770000"));
        salons.save(salon);
    }
}
