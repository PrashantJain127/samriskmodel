package com.samrisk.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import com.samrisk.api.RiskScoreRequest;
import com.samrisk.api.RiskScoreResponse;
import com.samrisk.config.SamRiskProperties;

@Service
public class MlRiskScoringBridge {

    private final RestTemplate restTemplate;
    private final SamRiskProperties properties;

    public MlRiskScoringBridge(
            @Qualifier("samriskMlRestTemplate") RestTemplate restTemplate,
            SamRiskProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    public boolean isEnabled() {
        return properties.getScoring().isMlEnabled();
    }

    public RiskScoreResponse score(RiskScoreRequest request) {
        if (!isEnabled()) {
            throw new IllegalStateException("samrisk.scoring.ml-enabled is false");
        }
        String baseUrl = properties.getScoring().getBaseUrl();
        String url = baseUrl.replaceAll("/+$", "") + "/v1/score";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<RiskScoreRequest> entity = new HttpEntity<>(request, headers);
        try {
            ResponseEntity<RiskScoreResponse> response =
                    restTemplate.postForEntity(url, entity, RiskScoreResponse.class);
            return response.getBody();
        } catch (ResourceAccessException e) {
            throw new IllegalStateException(
                    "Cannot reach ML risk service at " + baseUrl + ". Start risk-scoring-sklearn.",
                    e);
        } catch (RestClientResponseException e) {
            throw new IllegalStateException(
                    "ML risk service error: HTTP "
                            + e.getStatusCode().value()
                            + " "
                            + e.getResponseBodyAsString(),
                    e);
        }
    }

    public boolean checkSidecarHealth() {
        String baseUrl = properties.getScoring().getBaseUrl();
        String url = baseUrl.replaceAll("/+$", "") + "/health";
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }
}


