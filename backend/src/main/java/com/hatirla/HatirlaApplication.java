package com.hatirla;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Modüler monolit. Her alt paket bir modül:
 * <ul>
 *   <li>catalog      – alanlar, konular, soru havuzu</li>
 *   <li>learning     – günlük set, cevaplar, aralıklı tekrar (SM-2)</li>
 *   <li>generation   – AI ile soru üretimi (RabbitMQ worker)</li>
 *   <li>notification – sabah push bildirimleri (RabbitMQ worker)</li>
 *   <li>shared       – ortak altyapı (RabbitMQ topolojisi)</li>
 * </ul>
 * Modül sınırları {@code ModularityTests} ile test edilir.
 */
@SpringBootApplication
@EnableScheduling
public class HatirlaApplication {

    public static void main(String[] args) {
        SpringApplication.run(HatirlaApplication.class, args);
    }
}
