package university;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import university.config.ApplicationConfig;
import university.config.ConfigurationException;
import university.model.Enrollment;
import university.monitoring.MetricsServer;
import university.repository.UniversityRepository;
import university.security.EnrollmentAccess;
import university.service.UniversityService;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class Main {

    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        try {
            Map<String, String> arguments = parseArguments(args);
            ApplicationConfig config = loadConfig(arguments);
            String mode = arguments.getOrDefault("mode", "demo");

            logger.info(
                    "Starting university application, mode={}, maxStudentsPerGroup={}, maxDisciplinesPerStudent={}",
                    mode,
                    config.getMaxStudentsPerGroup(),
                    config.getMaxDisciplinesPerStudent()
            );

            switch (mode) {
                case "startup-check" -> runStartupCheck(config);
                case "verify" -> runVerify(config);
                case "server" -> startServer(config);
                case "demo" -> runDemo(config);
                default -> throw new IllegalArgumentException("Unknown mode: " + mode);
            }
        } catch (ConfigurationException exception) {
            logger.error("Application stopped because configuration is invalid: {}", exception.getMessage());
            System.err.println("Configuration error: " + exception.getMessage());
            System.exit(2);
        } catch (RuntimeException exception) {
            logger.error("Application operation failed: {}", exception.getMessage(), exception);
            System.err.println("Error: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static ApplicationConfig loadConfig(Map<String, String> arguments) {
        if (arguments.containsKey("config")) {
            return ApplicationConfig.load(Path.of(arguments.get("config")));
        }

        String environment = arguments.getOrDefault("env", "dev");
        Path configDirectory = Path.of(arguments.getOrDefault("config-dir", "config"));
        return ApplicationConfig.loadEnvironment(environment, configDirectory);
    }

    private static void startServer(ApplicationConfig config) {
        try {
            MetricsServer.start(config);
        } catch (java.io.IOException exception) {
            logger.error("Failed to start metrics server", exception);
            throw new IllegalStateException("Failed to start metrics server", exception);
        }
    }

    private static void runStartupCheck(ApplicationConfig config) {
        UniversityService service = new UniversityService(new UniversityRepository(), config);
        service.createGroup(1, "IVT-21");
        service.createStudent(1, "Ivan Ivanov");
        service.addStudentToGroup(1, 1);
        System.out.println("STARTUP_OK");
        System.out.println("config=" + config.getSource());
        System.out.println("max.students.per.group=" + config.getMaxStudentsPerGroup());
        System.out.println("max.disciplines.per.student=" + config.getMaxDisciplinesPerStudent());
        logger.info("Startup check completed successfully");
    }

    private static void runDemo(ApplicationConfig config) {
        UniversityService service = new UniversityService(new UniversityRepository(), config);
        String accessKey = EnrollmentAccess.requireConfiguredKey();

        service.createGroup(1, "IVT-21");
        service.createStudent(1, "Ivan Ivanov");
        service.createStudent(2, "Petr Petrov");
        service.createCourse(1, "Java Programming");
        service.createCourse(2, "Databases");
        service.createCourse(3, "Networks");

        service.addStudentToGroup(1, 1);
        service.addStudentToGroup(2, 1);

        System.out.println("Students in group: " + service.getGroupStudentCount(1));
        System.out.println("Free seats in group: " + service.getFreeSeatsInGroup(1));

        service.enrollStudent(1, 1, accessKey);
        service.enrollStudent(1, 2, accessKey);

        try {
            service.enrollStudent(1, 1, accessKey);
        } catch (IllegalStateException exception) {
            System.out.println("Duplicate enrollment rejected: " + exception.getMessage());
        }

        try {
            service.enrollStudent(1, 3, accessKey);
        } catch (IllegalStateException exception) {
            System.out.println("Discipline limit rejected: " + exception.getMessage());
        }

        System.out.println("Enrollments:");
        for (Enrollment enrollment : service.listEnrollments()) {
            System.out.println(
                    " - " + enrollment.getStudent().getName() + " / " + enrollment.getCourse().getName()
            );
        }
    }

    private static void runVerify(ApplicationConfig config) {
        UniversityService service = new UniversityService(new UniversityRepository(), config);
        String accessKey = EnrollmentAccess.requireConfiguredKey();
        int maxStudents = config.getMaxStudentsPerGroup();
        int maxDisciplines = config.getMaxDisciplinesPerStudent();

        service.createGroup(1, "VERIFY-GROUP");
        service.createCourse(100, "OVERFLOW-COURSE");

        for (int i = 1; i <= maxStudents; i++) {
            service.createStudent(i, "Student " + i);
            service.addStudentToGroup(i, 1);
        }

        if (service.getGroupStudentCount(1) != maxStudents) {
            throw new IllegalStateException("Group student count does not match configured limit");
        }
        if (service.getFreeSeatsInGroup(1) != 0) {
            throw new IllegalStateException("Full group must have zero free seats");
        }

        int studentsBeforeOverflow = service.getGroupStudentCount(1);
        service.createStudent(maxStudents + 1, "Extra Student");
        boolean groupOverflowRejected = false;
        try {
            service.addStudentToGroup(maxStudents + 1, 1);
        } catch (IllegalStateException exception) {
            groupOverflowRejected = true;
        }
        if (!groupOverflowRejected) {
            throw new IllegalStateException("Group overflow was not rejected");
        }
        if (service.getGroupStudentCount(1) != studentsBeforeOverflow) {
            throw new IllegalStateException("Failed group overflow changed group state");
        }

        for (int i = 1; i <= maxStudents; i++) {
            service.enrollStudent(i, 100, accessKey);
        }

        int enrollmentsBeforeCapacityReject = service.listEnrollments().size();
        service.createGroup(3, "OTHER-GROUP");
        service.addStudentToGroup(maxStudents + 1, 3);
        boolean capacityRejected = false;
        try {
            service.enrollStudent(maxStudents + 1, 100, accessKey);
        } catch (IllegalStateException exception) {
            capacityRejected = true;
        }
        if (!capacityRejected) {
            throw new IllegalStateException("Course capacity overflow was not rejected");
        }
        if (service.listEnrollments().size() != enrollmentsBeforeCapacityReject) {
            throw new IllegalStateException("Failed capacity enrollment changed state");
        }

        UniversityService disciplineService = new UniversityService(new UniversityRepository(), config);
        disciplineService.createGroup(2, "DISCIPLINE-GROUP");
        disciplineService.createStudent(50, "Limit Student");
        disciplineService.addStudentToGroup(50, 2);

        for (int i = 1; i <= maxDisciplines; i++) {
            disciplineService.createCourse(i, "Discipline " + i);
            disciplineService.enrollStudent(50, i, accessKey);
        }

        int enrollmentsBeforeDisciplineReject = disciplineService.listStudentEnrollments(50).size();
        disciplineService.createCourse(maxDisciplines + 1, "Extra Discipline");
        boolean disciplineLimitRejected = false;
        try {
            disciplineService.enrollStudent(50, maxDisciplines + 1, accessKey);
        } catch (IllegalStateException exception) {
            disciplineLimitRejected = true;
        }
        if (!disciplineLimitRejected) {
            throw new IllegalStateException("Discipline limit was not rejected");
        }
        if (disciplineService.listStudentEnrollments(50).size() != enrollmentsBeforeDisciplineReject) {
            throw new IllegalStateException("Failed discipline enrollment changed state");
        }

        boolean duplicateRejected = false;
        try {
            disciplineService.enrollStudent(50, 1, accessKey);
        } catch (IllegalStateException exception) {
            duplicateRejected = true;
        }
        if (!duplicateRejected) {
            throw new IllegalStateException("Duplicate enrollment was not rejected");
        }
        if (disciplineService.listStudentEnrollments(50).size() != enrollmentsBeforeDisciplineReject) {
            throw new IllegalStateException("Duplicate enrollment changed state");
        }

        System.out.println("VERIFY_OK");
        System.out.println("max.students.per.group=" + maxStudents);
        System.out.println("max.disciplines.per.student=" + maxDisciplines);
        logger.info("Verification completed successfully");
    }

    private static Map<String, String> parseArguments(String[] args) {
        Map<String, String> arguments = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                throw new IllegalArgumentException("Unexpected argument: " + arg);
            }
            String key = arg.substring(2);
            if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                arguments.put(key, "true");
            } else {
                arguments.put(key, args[++i]);
            }
        }
        return arguments;
    }
}
