package university.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EnrollmentAccess {

    public static final String ENV_NAME = "ENROLLMENT_ACCESS_KEY";

    private static final Logger logger = LoggerFactory.getLogger(EnrollmentAccess.class);

    private EnrollmentAccess() {
    }

    public static String requireConfiguredKey() {
        String key = resolveConfiguredKey();
        if (key == null || key.isBlank()) {
            logger.error("Enrollment access key is not configured");
            throw new IllegalStateException(
                    "Environment variable " + ENV_NAME + " is required for enrollment changes"
            );
        }
        return key;
    }

    public static void validate(String providedKey) {
        String expectedKey = requireConfiguredKey();
        if (providedKey == null || providedKey.isBlank() || !expectedKey.equals(providedKey)) {
            logger.warn("Rejected enrollment modification: invalid access key");
            throw new SecurityException("Invalid enrollment access key");
        }
    }

    private static String resolveConfiguredKey() {
        String environmentKey = System.getenv(ENV_NAME);
        if (environmentKey != null && !environmentKey.isBlank()) {
            return environmentKey;
        }
        return System.getProperty(ENV_NAME);
    }
}
