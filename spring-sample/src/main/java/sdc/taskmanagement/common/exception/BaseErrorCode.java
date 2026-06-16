package sdc.taskmanagement.common.exception;

import java.io.Serializable;

public interface BaseErrorCode extends Serializable {
    String getCode();
    int getStatus();
    String getMessage();
}
