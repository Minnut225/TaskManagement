package sdc.taskmanagement.common.aop;

import org.springframework.stereotype.Component;

import sdc.taskmanagement.dto.announcement.AnnouncementContext;

/**
 * Thread-local holder for announcement context prepared by the service layer.
 * @version 1.0
 * @author Thanh
 */
@Component
public class AnnouncementContextHolder {

    private final ThreadLocal<AnnouncementContext> contextHolder = new ThreadLocal<>();

    /**
     * <PRE>
     * 1.Function name:
     *    set
     *
     * 2.The outline:
     *         Store announcement context for the current thread.
     *
     * 3.Function explanation:
     *         - Replace any previous context for the same thread.
     *         - Remove the thread-local value when the provided context is null.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param context announcement context to store
     */
    public void set(AnnouncementContext context) {
        if (context == null) {
            contextHolder.remove();
            return;
        }

        contextHolder.set(context);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    consume
     *
     * 2.The outline:
     *         Read and clear announcement context from the current thread.
     *
     * 3.Function explanation:
     *         - Return the current thread context if present.
     *         - Remove the stored value immediately after reading it.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @return current announcement context or null
     */
    public AnnouncementContext consume() {
        AnnouncementContext context = contextHolder.get();
        contextHolder.remove();
        return context;
    }

    /**
     * <PRE>
     * 1.Function name:
     *    clear
     *
     * 2.The outline:
     *         Remove announcement context from the current thread.
     *
     * 3.Function explanation:
     *         - Clear the thread-local value to avoid thread reuse leakage.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     */
    public void clear() {
        contextHolder.remove();
    }
}