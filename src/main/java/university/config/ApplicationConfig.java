package university.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import university.monitoring.EnrollmentMetrics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ApplicationConfig {

    public static final String MAX_STUDENTS_PER_GROUP = "max.students.per.group";
    public static final String MAX_DISCIPLINES_PER_STUDENT = "max.disciplines.per.student";

    private static final Logger logger = LoggerFactory.getLogger(ApplicationConfig.class);

    private final int maxStudentsPerGroup;
    private final int maxDisciplinesPerStudent;
    private final String source;

    public ApplicationConfig(int maxStudentsPerGroup, int maxDisciplinesPerStudent, String source) {
        this.maxStudentsPerGroup = requirePositive(MAX_STUDENTS_PER_GROUP, maxStudentsPerGroup);
        this.maxDisciplinesPerStudent = requirePositive(MAX_DISCIPLINES_PER_STUDENT, maxDisciplinesPerStudent);
        this.source = source;
    }

    public static ApplicationConfig load(Path configFile) {
        if (configFile == null) {
            throw fail("Configuration file path must not be null");
        }

        if (!Files.isRegularFile(configFile)) {
            throw fail("Configuration file not found: " + configFile.toAbsolutePath());
        }

        Properties properties = new Properties();
        try (InputStream inputStream = Files.newInputStream(configFile)) {
            properties.load(inputStream);
        } catch (IOException exception) {
            logger.error("Failed to read configuration file {}", configFile.toAbsolutePath(), exception);
            EnrollmentMetrics.recordConfigError();
            throw new ConfigurationException(
                    "Failed to read configuration file: " + configFile.toAbsolutePath(),
                    exception
            );
        }

        int maxStudents = parseRequiredPositiveInt(properties, MAX_STUDENTS_PER_GROUP, configFile);
        int maxDisciplines = parseRequiredPositiveInt(properties, MAX_DISCIPLINES_PER_STUDENT, configFile);

        logger.info(
                "Loaded configuration from {}: {}={}, {}={}",
                configFile.toAbsolutePath(),
                MAX_STUDENTS_PER_GROUP,
                maxStudents,
                MAX_DISCIPLINES_PER_STUDENT,
                maxDisciplines
        );

        return new ApplicationConfig(maxStudents, maxDisciplines, configFile.toAbsolutePath().toString());
    }

    public static ApplicationConfig loadEnvironment(String environment, Path configDirectory) {
        if (environment == null || environment.isBlank()) {
            throw fail("Environment name must not be empty");
        }

        String normalized = environment.trim().toLowerCase();
        if (!normalized.equals("dev") && !normalized.equals("test")) {
            throw fail("Unsupported environment: " + environment + ". Use dev or test");
        }

        Path directory = configDirectory == null ? Path.of("config") : configDirectory;
        return load(directory.resolve(normalized + ".properties"));
    }

    public int getMaxStudentsPerGroup() {
        return maxStudentsPerGroup;
    }

    public int getMaxDisciplinesPerStudent() {
        return maxDisciplinesPerStudent;
    }

    public String getSource() {
        return source;
    }

    private static int parseRequiredPositiveInt(Properties properties, String key, Path configFile) {
        String rawValue = properties.getProperty(key);
        if (rawValue == null || rawValue.isBlank()) {
            throw fail("Required parameter is missing: " + key + " in " + configFile.toAbsolutePath());
        }

        int value;
        try {
            value = Integer.parseInt(rawValue.trim());
        } catch (NumberFormatException exception) {
            logger.error("Configuration parameter {} is not a number: {}", key, rawValue);
            EnrollmentMetrics.recordConfigError();
            throw new ConfigurationException(
                    "Configuration parameter " + key + " must be an integer, got: " + rawValue,
                    exception
            );
        }

        return requirePositive(key, value);
    }

    private static int requirePositive(String key, int value) {
        if (value <= 0) {
            throw fail("Configuration parameter " + key + " must be greater than zero, got: " + value);
        }
        return value;
    }

    private static ConfigurationException fail(String message) {
        logger.error("Configuration error: {}", message);
        EnrollmentMetrics.recordConfigError();
        return new ConfigurationException(message);
    }
}
