package com.example.backend_enrollment.config;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
@Configuration
@EnableScheduling
public class TempoConfig {
    @Bean Clock clock() { return Clock.system(ZoneId.of("America/Sao_Paulo")); }
}
