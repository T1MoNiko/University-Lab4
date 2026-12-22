package university.monitoring;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import university.config.ApplicationConfig;
import university.repository.UniversityRepository;
import university.service.UniversityService;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class MetricsServer {

    private static final Logger logger = LoggerFactory.getLogger(MetricsServer.class);

    public static void main(String[] args) throws IOException {
        ApplicationConfig config = ApplicationConfig.loadEnvironment("dev", java.nio.file.Path.of("config"));
        start(config);
    }

    public static void start(ApplicationConfig config) throws IOException {
        UniversityService service = new UniversityService(new UniversityRepository(), config);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 9091), 0);

        server.createContext("/metrics", exchange -> {
            if (!"GET".equals(exchange.getRequestMethod())) {
                send(exchange, 405, "Method not allowed");
                return;
            }
            send(exchange, 200, EnrollmentMetrics.scrape());
        });

        server.createContext("/health", exchange -> send(exchange, 200, "OK"));

        server.createContext("/groups", exchange -> handleCreateGroup(exchange, service));
        server.createContext("/students", exchange -> handleCreateStudent(exchange, service));
        server.createContext("/courses", exchange -> handleCreateCourse(exchange, service));
        server.createContext("/groups/add-student", exchange -> handleAddStudent(exchange, service));
        server.createContext("/enroll", exchange -> handleEnroll(exchange, service));
        server.createContext("/enrollments", exchange -> handleListEnrollments(exchange, service));
        server.createContext("/groups/free-seats", exchange -> handleFreeSeats(exchange, service));

        server.start();
        logger.info("Metrics server started on http://localhost:9091");
        System.out.println("SERVER_STARTED");
    }

    private static void handleCreateGroup(HttpExchange exchange, UniversityService service) throws IOException {
        Map<String, String> query = query(exchange);
        try {
            service.createGroup(parseInt(query.get("id")), query.get("name"));
            send(exchange, 200, "Group created");
        } catch (RuntimeException exception) {
            send(exchange, 400, exception.getMessage());
        }
    }

    private static void handleCreateStudent(HttpExchange exchange, UniversityService service) throws IOException {
        Map<String, String> query = query(exchange);
        try {
            service.createStudent(parseInt(query.get("id")), query.get("name"));
            send(exchange, 200, "Student created");
        } catch (RuntimeException exception) {
            send(exchange, 400, exception.getMessage());
        }
    }

    private static void handleCreateCourse(HttpExchange exchange, UniversityService service) throws IOException {
        Map<String, String> query = query(exchange);
        try {
            service.createCourse(parseInt(query.get("id")), query.get("name"));
            send(exchange, 200, "Course created");
        } catch (RuntimeException exception) {
            send(exchange, 400, exception.getMessage());
        }
    }

    private static void handleAddStudent(HttpExchange exchange, UniversityService service) throws IOException {
        Map<String, String> query = query(exchange);
        try {
            service.addStudentToGroup(parseInt(query.get("studentId")), parseInt(query.get("groupId")));
            send(exchange, 200, "Student added to group");
        } catch (RuntimeException exception) {
            send(exchange, 400, exception.getMessage());
        }
    }

    private static void handleEnroll(HttpExchange exchange, UniversityService service) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod()) && !"GET".equals(exchange.getRequestMethod())) {
            send(exchange, 405, "Use POST or GET");
            return;
        }

        Map<String, String> query = query(exchange);
        String path = exchange.getRequestURI().getPath();
        String[] parts = path.split("/");

        try {
            int studentId;
            int courseId;
            if (parts.length == 4) {
                studentId = Integer.parseInt(parts[2]);
                courseId = Integer.parseInt(parts[3]);
            } else {
                studentId = parseInt(query.get("studentId"));
                courseId = parseInt(query.get("courseId"));
            }

            String accessKey = exchange.getRequestHeaders().getFirst("X-Access-Key");
            if (accessKey == null) {
                accessKey = query.get("accessKey");
            }

            service.enrollStudent(studentId, courseId, accessKey);
            send(exchange, 200, "Enrollment successful");
        } catch (NumberFormatException exception) {
            send(exchange, 400, "Invalid ID");
        } catch (SecurityException exception) {
            send(exchange, 403, exception.getMessage());
        } catch (IllegalArgumentException exception) {
            send(exchange, 400, exception.getMessage());
        } catch (IllegalStateException exception) {
            send(exchange, 409, exception.getMessage());
        }
    }

    private static void handleListEnrollments(HttpExchange exchange, UniversityService service) throws IOException {
        send(exchange, 200, String.join("\n", service.describeEnrollments()));
    }

    private static void handleFreeSeats(HttpExchange exchange, UniversityService service) throws IOException {
        Map<String, String> query = query(exchange);
        try {
            int freeSeats = service.getFreeSeatsInGroup(parseInt(query.get("groupId")));
            send(exchange, 200, String.valueOf(freeSeats));
        } catch (RuntimeException exception) {
            send(exchange, 400, exception.getMessage());
        }
    }

    private static Map<String, String> query(HttpExchange exchange) {
        Map<String, String> values = new HashMap<>();
        String rawQuery = exchange.getRequestURI().getRawQuery();
        if (rawQuery == null || rawQuery.isBlank()) {
            return values;
        }
        for (String pair : rawQuery.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            values.put(key, value);
        }
        return values;
    }

    private static int parseInt(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Required numeric parameter is missing");
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid numeric parameter: " + value, exception);
        }
    }

    private static void send(HttpExchange exchange, int status, String message) throws IOException {
        byte[] response = message.getBytes(StandardCharsets.UTF_8);
        String contentType = exchange.getRequestURI().getPath().equals("/metrics")
                ? "text/plain; version=0.0.4; charset=UTF-8"
                : "text/plain; charset=UTF-8";
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, response.length);
        try (OutputStream stream = exchange.getResponseBody()) {
            stream.write(response);
        }
    }
}
