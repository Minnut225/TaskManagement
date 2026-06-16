package sdc.taskmanagement.model;

/**
 * Typed payload for add-member-to-project email template.
 * @version 1.0
 * @author Thanh
 */
public record AddMemberToProjectEmailData(
        String recipientName,
        String fullname,
        String projectName,
        String role,
        String projectUrl
) implements EmailData {
}

