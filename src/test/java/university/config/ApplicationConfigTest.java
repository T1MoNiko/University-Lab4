package university.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ApplicationConfigTest {

    @Test
    void loadsDevConfiguration() {
        ApplicationConfig config = ApplicationConfig.load(Path.of("config", "dev.properties"));

        assertEquals(3, config.getMaxStudentsPerGroup());
        assertEquals(2, config.getMaxDisciplinesPerStudent());
    }

    @Test
    void loadsTestConfiguration() {
        ApplicationConfig config = ApplicationConfig.loadEnvironment("test", Path.of("config"));

        assertEquals(5, config.getMaxStudentsPerGroup());
        assertEquals(4, config.getMaxDisciplinesPerStudent());
    }

    @Test
    void rejectsZeroLimit(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("zero.properties");
        Files.writeString(file, "max.students.per.group=0\nmax.disciplines.per.student=2\n");

        ConfigurationException exception = assertThrows(
                ConfigurationException.class,
                () -> ApplicationConfig.load(file)
        );
        assertTrue(exception.getMessage().contains("greater than zero"));
    }

    @Test
    void rejectsNegativeLimit(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("negative.properties");
        Files.writeString(file, "max.students.per.group=3\nmax.disciplines.per.student=-1\n");

        ConfigurationException exception = assertThrows(
                ConfigurationException.class,
                () -> ApplicationConfig.load(file)
        );
        assertTrue(exception.getMessage().contains("greater than zero"));
    }

    @Test
    void rejectsMissingConfigurationFile() {
        ConfigurationException exception = assertThrows(
                ConfigurationException.class,
                () -> ApplicationConfig.load(Path.of("config", "missing.properties"))
        );
        assertTrue(exception.getMessage().contains("Configuration file not found"));
    }

    @Test
    void rejectsMissingRequiredParameter(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("missing.properties");
        Files.writeString(file, "max.students.per.group=3\n");

        assertThrows(ConfigurationException.class, () -> ApplicationConfig.load(file));
    }

    @Test
    void rejectsNonNumericValue(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("invalid.properties");
        Files.writeString(file, "max.students.per.group=abc\nmax.disciplines.per.student=2\n");

        assertThrows(ConfigurationException.class, () -> ApplicationConfig.load(file));
    }
}
