package sdc.taskmanagement.model;

/**
 * Typed payload for registration email template.
 * @version 1.0
 * @author Thanh
 */
public record RegistrationEmailData(
        String fullName,
        String username,
        String email,
        String temporaryPassword,
        String changePasswordUrl
) implements EmailData {
}

