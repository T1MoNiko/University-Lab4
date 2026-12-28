package university.reliability;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import university.config.ApplicationConfig;
import university.repository.UniversityRepository;
import university.security.EnrollmentAccess;
import university.service.UniversityService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class UniversityReliabilityTest {

    private static final String TEST_ACCESS_KEY = "test-access-key";

    private UniversityService service;
    private String accessKey;

    @BeforeEach
    void setUp() {
//        org.junit.jupiter.api.Assertions.fail("Reliability failure");
        if (System.getenv(EnrollmentAccess.ENV_NAME) == null
                || System.getenv(EnrollmentAccess.ENV_NAME).isBlank()) {
            System.setProperty(EnrollmentAccess.ENV_NAME, TEST_ACCESS_KEY);
        }
        accessKey = EnrollmentAccess.requireConfiguredKey();
        service = new UniversityService(
                new UniversityRepository(),
                new ApplicationConfig(3, 2, "reliability-test")
        );
        service.createGroup(1, "IVT-21");
        service.createCourse(1, "Java");
        service.createCourse(2, "Databases");
        service.createCourse(3, "Networks");
    }

    @AfterEach
    void tearDown() {
        System.clearProperty(EnrollmentAccess.ENV_NAME);
    }

    @Test
    void rejectsEnrollmentWhenGroupHasNoFreeSeats() {
        fillCourseWithStudents(1);

        service.createGroup(2, "IVT-22");
        service.createStudent(10, "Extra");
        service.addStudentToGroup(10, 2);

        int enrollmentsBefore = service.listEnrollments().size();
        int freeSeatsBefore = service.getFreeSeatsInCourse(1);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.enrollStudent(10, 1, accessKey)
        );

        assertEquals("No available seats in the group", exception.getMessage());
        assertEquals(enrollmentsBefore, service.listEnrollments().size());
        assertEquals(freeSeatsBefore, service.getFreeSeatsInCourse(1));
        assertEquals(0, service.getFreeSeatsInCourse(1));
    }

    @Test
    void rejectsDuplicateEnrollmentWithoutChangingState() {
        prepareStudent(1, 1);
        service.enrollStudent(1, 1, accessKey);

        int enrollmentsBefore = service.listEnrollments().size();

        assertThrows(IllegalStateException.class, () -> service.enrollStudent(1, 1, accessKey));
        assertEquals(enrollmentsBefore, service.listEnrollments().size());
        assertEquals(1, service.listStudentEnrollments(1).size());
    }

    @Test
    void rejectsEnrollmentWhenDisciplineLimitExceeded() {
        prepareStudent(1, 1);
        service.enrollStudent(1, 1, accessKey);
        service.enrollStudent(1, 2, accessKey);

        int enrollmentsBefore = service.listEnrollments().size();

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.enrollStudent(1, 3, accessKey)
        );

        assertEquals("Student exceeded the maximum number of disciplines", exception.getMessage());
        assertEquals(enrollmentsBefore, service.listEnrollments().size());
        assertEquals(2, service.listStudentEnrollments(1).size());
    }

    @Test
    void rejectsEnrollmentWithInvalidParameters() {
        int enrollmentsBefore = service.listEnrollments().size();

        assertThrows(IllegalArgumentException.class, () -> service.enrollStudent(99, 1, accessKey));
        assertThrows(IllegalArgumentException.class, () -> service.createStudent(-1, "Bad"));
        assertThrows(IllegalArgumentException.class, () -> service.createCourse(5, "  "));

        assertEquals(enrollmentsBefore, service.listEnrollments().size());
    }

    @Test
    void rejectsAddingStudentWhenGroupIsFull() {
        for (int i = 1; i <= 3; i++) {
            service.createStudent(i, "Student " + i);
            service.addStudentToGroup(i, 1);
        }

        service.createStudent(4, "Overflow");
        int countBefore = service.getGroupStudentCount(1);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.addStudentToGroup(4, 1)
        );

        assertEquals("Study group has reached the maximum number of students", exception.getMessage());
        assertEquals(countBefore, service.getGroupStudentCount(1));
        assertEquals(0, service.getFreeSeatsInGroup(1));
    }

    @Test
    void allowsEnrollmentWhenDisciplineLimitIsReachedExactly() {
        prepareStudent(1, 1);
        service.enrollStudent(1, 1, accessKey);
        service.enrollStudent(1, 2, accessKey);

        assertEquals(2, service.listStudentEnrollments(1).size());
    }

    @Test
    void allowsEnrollmentWhenCourseLimitIsReachedExactly() {
        fillCourseWithStudents(1);
        assertEquals(3, service.listEnrollments().size());
        assertEquals(0, service.getFreeSeatsInCourse(1));
    }

    @Test
    void rejectsEnrollmentWhenCourseLimitIsExceeded() {
        fillCourseWithStudents(1);
        service.createGroup(2, "IVT-22");
        service.createStudent(20, "Late");
        service.addStudentToGroup(20, 2);

        int enrollmentsBefore = service.listEnrollments().size();
        assertThrows(IllegalStateException.class, () -> service.enrollStudent(20, 1, accessKey));
        assertEquals(enrollmentsBefore, service.listEnrollments().size());
    }

    @Test
    void rejectsEnrollmentWithoutAccessKey() {
        prepareStudent(1, 1);
        int enrollmentsBefore = service.listEnrollments().size();

        assertThrows(SecurityException.class, () -> service.enrollStudent(1, 1, "wrong-key"));
        assertEquals(enrollmentsBefore, service.listEnrollments().size());
    }

    private void prepareStudent(int studentId, int groupId) {
        service.createStudent(studentId, "Student " + studentId);
        service.addStudentToGroup(studentId, groupId);
    }

    private void fillCourseWithStudents(int courseId) {
        for (int i = 1; i <= 3; i++) {
            prepareStudent(i, 1);
            service.enrollStudent(i, courseId, accessKey);
        }
    }
}
