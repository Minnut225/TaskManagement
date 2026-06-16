package sdc.taskmanagement.model;

/**
 * Typed payload for system announcement email template.
 * @version 1.0
 * @author Thanh
 */
public record SystemAnnouncementEmailData(
        String message
) implements EmailData {
}

