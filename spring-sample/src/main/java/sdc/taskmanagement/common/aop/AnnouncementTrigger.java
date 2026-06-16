package sdc.taskmanagement.common.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import sdc.taskmanagement.enums.ActionType;

/**
 * Marker annotation for business actions that should publish announcements.
 * @version 1.0
 * @author Thanh
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AnnouncementTrigger {
    ActionType value();
}

