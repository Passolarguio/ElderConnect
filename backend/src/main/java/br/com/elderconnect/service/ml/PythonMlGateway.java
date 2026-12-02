package br.com.elderconnect.service.ml;

import br.com.elderconnect.dto.MlPredictionRequest;
import br.com.elderconnect.dto.MlPredictionResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** A API Spring consulta o Python somente no servidor. Conexao limitada a 3 s. */
@Component
public class PythonMlGateway implements MlGateway {
    private final RestClient client;

    public PythonMlGateway(@Value("${ML_SERVICE_URL:http://127.0.0.1:8001}") String baseUrl) {
        String url = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        URI parsed = URI.create(url);
        if (!("http".equalsIgnoreCase(parsed.getScheme()) || "https".equalsIgnoreCase(parsed.getScheme()))
                || parsed.getHost() == null || parsed.getUserInfo() != null
                || parsed.getFragment() != null || parsed.getQuery() != null) {
            throw new IllegalArgumentException("ML_SERVICE_URL deve apontar para uma API HTTP(S) valida.");
        }
        HttpClient jdk = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @Override
    public MlPredictionResponse predict(MlPredictionRequest input) {
        return client.post().uri("/predict")
                .contentType(MediaType.APPLICATION_JSON)
                .body(input)
                .retrieve().body(MlPredictionResponse.class);
    }
}
