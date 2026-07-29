package com.yourjavaguy.devlens.inspect;

public record EndpointChange(
        EndpointChangeKind kind,
        String httpMethod,
        String path,
        String declaringType,
        String detail) {

    public static EndpointChange added(HttpEndpoint endpoint) {
        return new EndpointChange(EndpointChangeKind.ADDED, endpoint.httpMethod(), endpoint.path(),
                endpoint.declaringType(), endpoint.handlerSignature());
    }

    public static EndpointChange removed(HttpEndpoint endpoint) {
        return new EndpointChange(EndpointChangeKind.REMOVED, endpoint.httpMethod(), endpoint.path(),
                endpoint.declaringType(), endpoint.handlerSignature());
    }

    public static EndpointChange signatureChanged(HttpEndpoint before, HttpEndpoint after) {
        var detail = "%s %s → %s %s".formatted(
                before.returnType(), before.handlerSignature(),
                after.returnType(), after.handlerSignature());
        return new EndpointChange(EndpointChangeKind.SIGNATURE_CHANGED, after.httpMethod(), after.path(),
                after.declaringType(), detail);
    }

    public String describe() {
        return "%s %s %s (%s)".formatted(kind, httpMethod, path, detail);
    }
}
