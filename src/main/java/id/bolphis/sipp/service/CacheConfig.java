package id.bolphis.sipp.service;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.TimeUnit;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Konfigurasi Caffeine Cache pada Spring Cache Abstraction.
 * ASR-001 (Performance): membatasi maksimum 1.000 entri & TTL 60 detik
 * agar jejak memori cache katalog & ringkasan stok selalu jauh di bawah 100 MB.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager("ringkasanStok", "katalogProduk");
        manager.setCaffeine(
            Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfterWrite(60, TimeUnit.SECONDS)
                .recordStats()
        );
        return manager;
    }
}
