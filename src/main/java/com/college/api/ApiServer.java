package com.college.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

/** REST API ("api" service, port 4000): /students CRUD backed by Postgres (DATABASE_URL). */
public class ApiServer {
    private static final List<String> STATUSES = List.of("Active", "On Leave", "Graduated", "Suspended");

    private final StudentRepository repo;

    ApiServer(StudentRepository repo) {
        this.repo = repo;
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "4000"));
        String dbUrl = System.getenv("DATABASE_URL");
        StudentRepository repo;
        if (dbUrl == null || dbUrl.isBlank()) {
            System.out.println("DATABASE_URL not set - using in-memory storage");
            repo = new InMemoryStudentRepository();
        } else {
            repo = new PostgresStudentRepository(dbUrl);
            System.out.println("Connected to Postgres");
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        ApiServer api = new ApiServer(repo);
        server.createContext("/", api::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("API listening on port " + port);
    }

    private void handle(HttpExchange ex) throws IOException {
        try {
            String[] parts = ex.getRequestURI().getPath().replaceAll("^/+|/+$", "").split("/");
            String method = ex.getRequestMethod();

            if (parts.length == 1 && parts[0].equals("health")) {
                send(ex, 200, "{\"status\":\"ok\"}");
            } else if (parts[0].equals("students") && parts.length == 1) {
                if (method.equals("GET")) {
                    send(ex, 200, Json.write(repo.findAll()));
                } else if (method.equals("POST")) {
                    Student s = parse(ex);
                    send(ex, 201, Json.write(repo.create(s)));
                } else {
                    send(ex, 405, error("Method not allowed"));
                }
            } else if (parts[0].equals("students") && parts.length == 2) {
                long id = Long.parseLong(parts[1]);
                if (method.equals("PUT")) {
                    Optional<Student> updated = repo.update(id, parse(ex));
                    if (updated.isPresent()) {
                        send(ex, 200, Json.write(updated.get()));
                    } else {
                        send(ex, 404, error("Student not found"));
                    }
                } else if (method.equals("DELETE")) {
                    if (repo.delete(id)) {
                        send(ex, 204, "");
                    } else {
                        send(ex, 404, error("Student not found"));
                    }
                } else {
                    send(ex, 405, error("Method not allowed"));
                }
            } else {
                send(ex, 404, error("Not found"));
            }
        } catch (ConflictException e) {
            send(ex, 409, error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            send(ex, 400, error(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, error("Internal server error"));
        }
    }

    private static Student parse(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> m = Json.parseObject(body);
        String name = required(m, "name");
        String rollNo = required(m, "rollNo");
        String department = required(m, "department");
        String email = m.getOrDefault("email", "").trim();
        if (!email.isEmpty() && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("email is not valid");
        }
        String phone = m.getOrDefault("phone", "").trim();
        if (!phone.isEmpty() && !phone.matches("^[0-9+\\-\\s]{7,15}$")) {
            throw new IllegalArgumentException("phone is not valid");
        }
        String status = m.getOrDefault("status", "Active").trim();
        if (!STATUSES.contains(status)) {
            throw new IllegalArgumentException("status must be one of " + STATUSES);
        }
        int year;
        double cgpa;
        try {
            year = Integer.parseInt(required(m, "year"));
            cgpa = Double.parseDouble(m.getOrDefault("cgpa", "0").isBlank() ? "0" : m.get("cgpa"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("year and cgpa must be numbers");
        }
        if (year < 1 || year > 4) {
            throw new IllegalArgumentException("year must be between 1 and 4");
        }
        if (cgpa < 0 || cgpa > 10) {
            throw new IllegalArgumentException("cgpa must be between 0 and 10");
        }
        return new Student(0, name, rollNo, department, year, email, phone, cgpa, status);
    }

    private static String required(Map<String, String> m, String key) {
        String v = m.get(key);
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return v.trim();
    }

    private static String error(String message) {
        return "{\"error\":" + Json.quote(message) + "}";
    }

    private static void send(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, status == 204 ? -1 : bytes.length);
        if (status != 204) {
            ex.getResponseBody().write(bytes);
        }
        ex.close();
    }
}
