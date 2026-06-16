package sdc.taskmanagement.service;

import sdc.taskmanagement.dto.announcement.AnnouncementContext;

/**
 * Asynchronous announcement service contract.
 * @version 1.0
 * @author Thanh
 */
public interface AnnouncementAsyncService {

    /**
     * <PRE>
     * 1.Function name:
     *    publish
     *
     * 2.The outline:
     *         Process a prepared announcement context asynchronously.
     *
     * 3.Function explanation:
     *         Receive a fully prepared announcement context from the service layer.
     *         Persist the corresponding system log without additional repository access.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param context announcement context prepared by the service layer
     */
    void publish(AnnouncementContext context);
}

