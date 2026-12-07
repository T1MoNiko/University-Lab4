
package university.monitoring;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import university.model.Course;
import university.model.Enrollment;
import university.model.Student;
import university.repository.InMemoryCourseRepository;
import university.service.EnrollmentService;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class MetricsServer {

    private static final Logger logger =
            LoggerFactory.getLogger(MetricsServer.class);

    public static void main(String[] args) throws IOException {

        EnrollmentService service = new EnrollmentService(
                new InMemoryCourseRepository()
        );

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 9091),
                0
        );

        server.createContext("/metrics", exchange -> {

            if (!"GET".equals(exchange.getRequestMethod())) {
                send(exchange, 405, "Method not allowed");
                return;
            }

            send(
                    exchange,
                    200,
                    EnrollmentMetrics.registry().scrape()
            );
        });

        server.createContext("/enroll", exchange -> {

            if (!"POST".equals(exchange.getRequestMethod())) {
                send(exchange, 405, "Use POST");
                return;
            }

            String[] parts =
                    exchange.getRequestURI().getPath().split("/");

            if (parts.length != 4) {
                send(exchange, 400, "Use /enroll/{studentId}/{courseId}");
                return;
            }

            try {
                int studentId = Integer.parseInt(parts[2]);
                int courseId = Integer.parseInt(parts[3]);

                if (studentId <= 0 || courseId <= 0) {
                    send(exchange, 400, "IDs must be positive");
                    return;
                }

                Student student = new Student(
                        studentId,
                        "Student " + studentId
                );

                Course course = new Course(
                        courseId,
                        "Course " + courseId
                );

                service.enroll(new Enrollment(student, course));

                send(exchange, 200, "Enrollment successful");

            } catch (NumberFormatException e) {
                send(exchange, 400, "Invalid ID");
            } catch (IllegalStateException e) {
                send(exchange, 409, e.getMessage());
            }
        });

        server.start();

        logger.info("Metrics server started on http://localhost:9091");
    }

    private static void send(
            HttpExchange exchange,
            int status,
            String message
    ) throws IOException {

        byte[] response = message.getBytes(StandardCharsets.UTF_8);

        String contentType =
                exchange.getRequestURI().getPath().equals("/metrics")
                        ? "text/plain; version=0.0.4; charset=UTF-8"
                        : "text/plain; charset=UTF-8";

        exchange.getResponseHeaders().set(
                "Content-Type",
                contentType
        );

        exchange.sendResponseHeaders(status, response.length);

        try (OutputStream stream = exchange.getResponseBody()) {
            stream.write(response);
        }
    }
}
