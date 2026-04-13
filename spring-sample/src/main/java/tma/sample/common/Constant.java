/*
 * Demo project
 */

package tma.sample.common;

/**
 * The Class Constant containing application-wide constant values.
 */
public class Constant {

    /** Base directory. */
    public static final String BASE_DIRECTORY = "base.directory";

    /** The Constant SAMPLE_CONFIG. */
    public static final String SAMPLE_CONFIG = "/sample.conf";

    /** Path of Logback.xml for SAMPLE RESOURCE. */
    public static final String LOG_BACK_PATH = "/logback.xml";

    /** Header HEADER_USER_ID. */
    public static final String HEADER_USER_ID = "UserID";

    /** The Constant HEADER_MODULE_ID. */
    public static final String HEADER_MODULE_ID = "ModuleID";

    /** The Constant MODULE_ACCESS_FILE for common access configuration. */
    public static final String MODULE_ACCESS_FILE = "/access/module_access.json";

    /**
     * Contains JSON schema related constants.
     */
    public static final class JsonSchema {

        /** The Constant MODULE_ACCESS. */
        public static final String MODULE_ACCESS = "/jsonSchema/module_access.json";

    }

    /**
     * Contains configuration property constants.
     */
    public static final class ConfigProperties {

        /** The MODULE_ID constant. */
        public static final String MODULE_ID = "moduleId";

        /** The USER_ID constant. */
        public static final String USER_ID = "userId";

    }

}
