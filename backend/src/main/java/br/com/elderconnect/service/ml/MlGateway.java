package br.com.elderconnect.service.ml;

import br.com.elderconnect.dto.MlPredictionRequest;
import br.com.elderconnect.dto.MlPredictionResponse;

/** Contrato entre Spring e o modelo Python (do colega ou experimental). */
public interface MlGateway {
    MlPredictionResponse predict(MlPredictionRequest request);
}
