package com.assurance.aws_curso.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class ConsultaCepHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {

        Map<String, Object> response = new HashMap<>();

        try {
            String cep = extrairCep(event);

            if (cep == null || cep.isBlank()) {
                response.put("erro", "Informe o parametro 'cep'");
                return response;
            }

            cep = cep.replaceAll("[^0-9]", "");

            if (cep.length() != 8) {
                response.put("erro", "CEP deve conter 8 digitos");
                return response;
            }

            String resultadoJson = consultarViaCep(cep);
            response.put("resultado", resultadoJson);

        } catch (Exception e) {
            context.getLogger().log("Erro ao consultar CEP: " + e.getMessage());
            response.put("erro", "Erro interno ao consultar o CEP");
        }

        return response;
    }

    @SuppressWarnings("unchecked")
    private String extrairCep(Map<String, Object> event) throws IOException {
        // Caso 1: invocação direta -> {"cep": "16308036"}
        if (event.containsKey("cep")) {
            Object cepValue = event.get("cep");
            return cepValue != null ? cepValue.toString() : null;
        }

        // Caso 2: Function URL / API Gateway -> {"body": "{\"cep\":\"16308036\"}"}
        if (event.containsKey("body")) {
            Object bodyObj = event.get("body");
            if (bodyObj instanceof String bodyStr && !bodyStr.isBlank()) {
                Map<String, Object> parsedBody = objectMapper.readValue(bodyStr, Map.class);
                Object cepValue = parsedBody.get("cep");
                return cepValue != null ? cepValue.toString() : null;
            }
        }

        return null;
    }

    private String consultarViaCep(String cep) throws IOException {
        String url = "https://viacep.com.br/ws/" + cep + "/json/";

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpGet request = new HttpGet(url);
            return httpClient.execute(request, httpResponse ->
                    new String(httpResponse.getEntity().getContent().readAllBytes())
            );
        }
    }
}