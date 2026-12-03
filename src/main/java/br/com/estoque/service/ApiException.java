package br.com.estoque.service;

public class ApiException extends RuntimeException {
    private final int statusCode;

    public ApiException(int statusCode) {
        super("A API retornou HTTP " + statusCode + ".");
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
