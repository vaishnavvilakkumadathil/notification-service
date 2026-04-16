package com.booking.notification.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
@Slf4j
public class IpGeolocationClient {

    private final WebClient webClient;

    public IpGeolocationClient() {
        this.webClient = WebClient.builder()
                .baseUrl("http://ip-api.com/json")
                .build();
    }

    public GeolocationData getGeolocationData(String ipAddress) {
        try {
            if (ipAddress == null || ipAddress.isEmpty() ||
                ipAddress.equals("0:0:0:0:0:0:0:1") || ipAddress.equals("127.0.0.1")) {
                log.warn("Invalid or localhost IP address: {}", ipAddress);
                return createDefaultGeolocationData();
            }

            log.info("Fetching geolocation data for IP: {}", ipAddress);

            GeolocationData data = webClient.get()
                    .uri("/{ip}?fields=status,country,city,regionName", ipAddress)
                    .retrieve()
                    .bodyToMono(GeolocationData.class)
                    .timeout(Duration.ofSeconds(5))
                    .onErrorResume(e -> {
                        log.error("Error fetching geolocation data: {}", e.getMessage());
                        return Mono.just(createDefaultGeolocationData());
                    })
                    .block();

            if (data != null && "success".equals(data.getStatus())) {
                log.info("Geolocation data retrieved successfully: country={}", data.getCountry());
                return data;
            } else {
                log.warn("Failed to retrieve geolocation data, using default");
                return createDefaultGeolocationData();
            }
        } catch (Exception e) {
            log.error("Exception while fetching geolocation data: {}", e.getMessage());
            return createDefaultGeolocationData();
        }
    }

    private GeolocationData createDefaultGeolocationData() {
        GeolocationData data = new GeolocationData();
        data.setStatus("fail");
        data.setCountry("Unknown");
        data.setCity("Unknown");
        data.setRegionName("Unknown");
        return data;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GeolocationData {
        private String status;
        private String country;
        private String city;
        private String regionName;
    }
}
