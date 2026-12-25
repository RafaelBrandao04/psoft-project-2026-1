package pt.psoft.g1.psoftg1.external.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * External non-critical quote service with short timeout and graceful fallback (ASR-AVAIL / ISSUE-04).
 * Never propagates HTTP 500 to /api/readers/{year}/{seq} when API Ninjas is unavailable or slow.
 */
@Service
public class ApiNinjasService {

    private static final Logger log = LoggerFactory.getLogger(ApiNinjasService.class);

    private final WebClient webClient;
    private final String apiKey;
    private final long timeoutMs;

    @Autowired
    public ApiNinjasService(
            @Value("${api.ninjas.base-url:https://api.api-ninjas.com/v1/}") String baseUrl,
            @Value("${my.ninjas-key:}") String apiKey,
            @Value("${api.ninjas.timeout-ms:1500}") long timeoutMs) {
        this(WebClient.builder().baseUrl(baseUrl).build(), apiKey, timeoutMs);
    }

    public ApiNinjasService(WebClient webClient, String apiKey, long timeoutMs) {
        this.webClient = webClient;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.timeoutMs = timeoutMs > 0 ? timeoutMs : 1500L;
    }

    public String getRandomEventFromYearMonth(int year, int month) {
        if (webClient == null || apiKey.isEmpty()) {
            return "";
        }
        try {
            List<HistoricalEventsResponse> responseList = webClient.get()
                    .uri("historicalevents?year={year}&month={month}", year, month)
                    .header("X-Api-Key", apiKey)
                    .retrieve()
                    .bodyToFlux(HistoricalEventsResponse.class)
                    .collectList()
                    .block(Duration.ofMillis(timeoutMs));

            if (responseList != null && !responseList.isEmpty()) {
                int idx = ThreadLocalRandom.current().nextInt(responseList.size());
                String event = responseList.get(idx).getEvent();
                return event != null ? event : "";
            }
        } catch (RuntimeException ex) {
            log.warn("[API-NINJAS] Graceful fallback triggered for {}/{}: {}", year, month, ex.getMessage());
        }
        return "";
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class HistoricalEventsResponse {
        private String year;
        private String month;
        private String day;
        private String event;
    }
}
