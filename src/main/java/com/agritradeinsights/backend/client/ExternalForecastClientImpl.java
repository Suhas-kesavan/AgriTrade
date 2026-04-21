package com.agritradeinsights.backend.client;

import com.agritradeinsights.backend.dto.CropRecommendationDto;
import com.agritradeinsights.backend.dto.ExternalForecastRequestDto;
import com.agritradeinsights.backend.dto.ForecastDto;
import com.agritradeinsights.backend.dto.YieldRecommendationRequestDto;
import com.agritradeinsights.backend.dto.external.PricePredictionRequestDto;
import com.agritradeinsights.backend.dto.external.PricePredictionResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ExternalForecastClientImpl implements ExternalForecastClient {

    private static final Logger log = LoggerFactory.getLogger(ExternalForecastClientImpl.class);

    private final WebClient webClient;

    @Value("${external.forecast.api.enabled:false}")
    private boolean enabled;

    @Value("${external.forecast.api.url}")
    private String apiUrl;

    @Value("${external.forecast.api.timeout.ms:5000}")
    private int timeoutMs;

    @Autowired
    public ExternalForecastClientImpl(WebClient.Builder webClientBuilder,
                                      @Value("${external.forecast.api.url}") String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            log.warn("external.forecast.api.url is not configured. External client calls might fail.");
            this.webClient = webClientBuilder.build();
        } else {
            this.webClient = webClientBuilder.baseUrl(baseUrl).build();
            this.apiUrl = baseUrl;
        }
    }

    @Override
    public Optional<PricePredictionResponseDto> predictPrice(PricePredictionRequestDto requestData) {
        if (!enabled) {
            log.debug("External forecast API client is disabled.");
            return Optional.empty();
        }
        if (this.apiUrl == null || this.apiUrl.isBlank()) {
            log.warn("External forecast API URL is not configured.");
            return Optional.empty();
        }

        String predictPath = "/predict";
        log.info("Calling external price prediction API at: {}{}", this.apiUrl, predictPath);
        log.debug("Prediction Request Data: Commodity={}, Date={}, State={}",
                requestData.getCommodity(), requestData.getDate(), requestData.getState());

        try {
            PricePredictionResponseDto response = webClient.post()
                    .uri(predictPath)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(requestData)
                    .retrieve()
                    .bodyToMono(PricePredictionResponseDto.class)
                    .timeout(Duration.ofMillis(timeoutMs))
                    .retryWhen(Retry.backoff(2, Duration.ofSeconds(1))
                            .maxBackoff(Duration.ofSeconds(5))
                            .filter(throwable -> throwable instanceof java.util.concurrent.TimeoutException ||
                                    (throwable instanceof WebClientResponseException &&
                                            ((WebClientResponseException) throwable).getStatusCode().is5xxServerError()))
                            .doBeforeRetry(retrySignal -> log.warn("Retrying external API call due to error: {}", retrySignal.failure()))
                    )
                    .block();

            log.info("Received successful response from prediction API.");
            log.debug("Prediction Response Data: {}", response);
            return Optional.ofNullable(response);

        } catch (WebClientResponseException e) {
            // Log the error as before
            log.error("Error response from external prediction API: Status={}, Response Body='{}'",
                    e.getStatusCode(), e.getResponseBodyAsString());
            // <<< MODIFICATION: Re-throw the exception >>>
            throw e;
        } catch (Exception e) {
            // For other exceptions (timeout, connection refused), we might still return Optional.empty()
            // or wrap them in a custom unchecked exception if the DataLoader needs to differentiate.
            // For now, let's keep returning Optional.empty for these non-HTTP errors.
            log.error("Non-HTTP error calling external prediction API (URL: {}): {}", this.apiUrl + predictPath, e.getMessage(), e);
            return Optional.empty();
        }
    }

    @Override
    public Optional<ForecastDto> fetchExternalForecast(ExternalForecastRequestDto requestData) {
        log.warn("Generic fetchExternalForecast method called but not implemented.");
        return Optional.empty();
    }

    @Override
    public Optional<Map<String, List<CropRecommendationDto>>> getYieldRecommendations(YieldRecommendationRequestDto requestData) {
        if (!enabled) {
            log.debug("External forecast API client is disabled.");
            return Optional.empty();
        }
        if (this.apiUrl == null || this.apiUrl.isBlank()) {
            log.warn("External forecast API URL is not configured.");
            return Optional.empty();
        }

        String recommendUrl = "/yield-recommendation";
        log.info("Calling external yield recommendation API at: {}{}", this.apiUrl, recommendUrl);
        log.debug("Yield Recommendation Request Data: State={}, District={}, Year={}",
                requestData.getState(), requestData.getDistrict(), requestData.getCropYear());

        try {
            ParameterizedTypeReference<Map<String, List<CropRecommendationDto>>> responseType = new ParameterizedTypeReference<>() {};
            Map<String, List<CropRecommendationDto>> response = webClient.post()
                    .uri(recommendUrl)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(requestData)
                    .retrieve()
                    .bodyToMono(responseType)
                    .timeout(Duration.ofMillis(timeoutMs * 2)) // Longer timeout
                    .retryWhen(Retry.backoff(2, Duration.ofSeconds(2))
                            .maxBackoff(Duration.ofSeconds(10))
                            .filter(throwable -> throwable instanceof java.util.concurrent.TimeoutException ||
                                    (throwable instanceof WebClientResponseException &&
                                            ((WebClientResponseException) throwable).getStatusCode().is5xxServerError()))
                            .doBeforeRetry(retrySignal -> log.warn("Retrying yield recommendation API call due to error: {}", retrySignal.failure()))
                    )
                    .block();

            log.info("Received successful response from yield recommendation API.");
            log.debug("Yield Recommendation Response Data (size): {}", response != null ? response.size() : "null");
            return Optional.ofNullable(response);

        } catch (WebClientResponseException e) {
            log.error("Error response from external yield recommendation API: Status={}, Body='{}'",
                    e.getStatusCode(), e.getResponseBodyAsString());
            // <<< MODIFICATION: Re-throw the exception >>>
            throw e;
        } catch (Exception e) {
            log.error("Non-HTTP error calling external yield recommendation API (URL: {}): {}", this.apiUrl + recommendUrl, e.getMessage(), e);
            return Optional.empty();
        }
    }
}
