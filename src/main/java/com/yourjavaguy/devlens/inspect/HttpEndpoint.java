package com.yourjavaguy.devlens.inspect;

public record HttpEndpoint(
        String httpMethod,
        String path,
        String declaringType,
        String handlerSignature,
        String returnType) {

    public String describe() {
        return "%s %s → %s.%s".formatted(httpMethod, path, declaringType, handlerSignature);
    }

    public String identity() {
        return httpMethod + " " + path;
    }
}
