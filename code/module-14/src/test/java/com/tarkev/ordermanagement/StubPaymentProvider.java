package com.tarkev.ordermanagement;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

public final class StubPaymentProvider {

    public enum Behaviour { SUCCEED, REJECT, PROCESS, SUCCEED_BUT_ANSWER_LATE, LOSE_REQUEST }

    public record RefundCall(String paymentReference, String merchantReference,
            long amount) {
    }

    private record Refund(RefundCall call, String status, String reference) {
    }

    private final HttpServer server;
    private final Duration late;
    private final Map<String, Refund> refunds = new ConcurrentHashMap<>();
    private final List<RefundCall> refundCalls = new CopyOnWriteArrayList<>();
    private volatile Behaviour behaviour = Behaviour.SUCCEED;

    public StubPaymentProvider(Duration late) throws IOException {
        this.late = late;
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/payments", this::payment);
        server.createContext("/refunds", this::refund);
        server.start();
    }

    public String baseUrl() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public void reset() {
        refunds.clear();
        refundCalls.clear();
        behaviour = Behaviour.SUCCEED;
    }

    public void nextRefunds(Behaviour behaviour) {
        this.behaviour = behaviour;
    }

    public void finishProcessing() {
        refunds.replaceAll((key, refund) -> refund.status().equals("processing")
                ? new Refund(refund.call(), "succeeded", newReference("ref_"))
                : refund);
    }

    public List<RefundCall> refundCalls() {
        return List.copyOf(refundCalls);
    }

    public long refundsExecuted() {
        return refunds.values().stream()
                .filter(refund -> refund.status().equals("succeeded")).count();
    }

    private void payment(HttpExchange exchange) throws IOException {
        exchange.getRequestBody().readAllBytes();
        answer(exchange, 200, """
                {"status": "approved", "reference": "%s"}"""
                .formatted(newReference("pay_")));
    }

    private void refund(HttpExchange exchange) throws IOException {
        if (exchange.getRequestMethod().equals("GET")) {
            String merchantReference = exchange.getRequestURI().getQuery()
                    .substring("merchantReference=".length());
            Refund refund = refunds.get(merchantReference);
            answer(exchange, refund == null ? 404 : 200,
                    refund == null ? "{}" : json(refund));
            return;
        }
        JsonNode body = JsonMapper.shared().readTree(new String(
                exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        RefundCall call = new RefundCall(body.get("paymentReference").asString(),
                body.get("merchantReference").asString(), body.get("amount").asLong());
        Behaviour now = behaviour;
        if (now == Behaviour.LOSE_REQUEST) {
            pause(late);
            exchange.close();
            return;
        }
        refundCalls.add(call);
        Refund refund = refunds.computeIfAbsent(call.merchantReference(),
                key -> switch (now) {
                    case REJECT -> new Refund(call, "rejected", null);
                    case PROCESS -> new Refund(call, "processing", null);
                    default -> new Refund(call, "succeeded", newReference("ref_"));
                });
        if (!refund.call().equals(call)) {
            answer(exchange, 409, """
                    {"code": "merchant_reference_conflict"}""");
            return;
        }
        if (now == Behaviour.SUCCEED_BUT_ANSWER_LATE) {
            pause(late);
        }
        answer(exchange, 200, json(refund));
    }

    private static String json(Refund refund) {
        return switch (refund.status()) {
            case "succeeded" -> """
                    {"status": "succeeded", "reference": "%s"}"""
                    .formatted(refund.reference());
            case "rejected" -> """
                    {"status": "rejected", "reason": "payment_not_refundable"}""";
            default -> """
                    {"status": "processing"}""";
        };
    }

    private static String newReference(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "");
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void answer(HttpExchange exchange, int status, String json)
            throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }
}
