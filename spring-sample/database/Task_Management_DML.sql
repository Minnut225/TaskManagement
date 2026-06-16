INSERT INTO "users"
  (fullname, email, phone, username, password, status, role)
VALUES
  ('Nguyễn Minh Quân', 'quan.nguyen@demo.com', '0901234567', 'quanadmin', '$2y$10$siNBZq0yr2pEufmYfCst4eMDSniKe3uC.ki83vOsdRGtwoiudl8Gm', 'ACTIVATE', 'ADMIN')
RETURNING id, fullname, email, username, role, status;

INSERT INTO email_templates (id, email_type, subject, content, is_active, version, created_at, updated_at)
VALUES
(gen_random_uuid(), 'REGISTRATION', 'Welcome to Task Management', '<h2>Hello [[${fullName}]]</h2><p>Your account has been created.</p>', TRUE, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(gen_random_uuid(), 'PROJECT_INVITE', 'You have been added to a project', '<h2>Hello [[${recipientName}]]</h2><p>You were added to [[${projectName}]].</p>', TRUE, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(gen_random_uuid(), 'SYSTEM_ANNOUNCEMENT', 'System announcement', '<h2>System Announcement</h2><p>[[${message}]]</p>', TRUE, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(gen_random_uuid(), 'TASK_ASSIGNMENT', 'Task assignment notification', '<h2>Hello [[${memberName}]]</h2><p>You are assigned task [[${taskName}]].</p>', TRUE, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(gen_random_uuid(), 'TASK_STATUS_UPDATE', 'Task status updated', '<h2>Hello [[${pmName}]]</h2><p>Task [[${taskName}]] changed to [[${newStatus}]].</p>', TRUE, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

INSERT INTO public.email_templates 
    (id, email_type, subject, content, is_active, version, created_at, updated_at)
VALUES
    -- 1. PROJECT_INVITE
    ('f47ac10b-58cc-4372-a567-0e02b2c3d479', 
     'PROJECT_INVITE', 
     'You have been added to a project', 
     $$<!DOCTYPE html>
<html lang="en" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8" />
    <title>Project Invite</title>
</head>
<body style="margin:0; padding:40px 20px; background-color:#f4f7fa; font-family:'Helvetica Neue', Helvetica, Arial, sans-serif; line-height:1.5; color:#333333;">
    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:600px; margin:0 auto; background-color:#ffffff; border-radius:8px; box-shadow:0 4px 12px rgba(0,0,0,0.08); overflow:hidden;">
        <tr>
            <td style="padding:40px 35px 35px 35px;">
                <h2 style="margin:0 0 28px 0; font-size:28px; font-weight:600; color:#1f2a44;">
                    Hello <span th:text="${recipientName}" style="color:#1f2a44;">Member</span>,
                </h2>
                <p style="margin:0 0 20px 0; font-size:17px; color:#444444;">
                    You have been added to project 
                    <strong th:text="${projectName}" style="color:#1f2a44; font-weight:600;">Project</strong>.
                </p>
                <p style="margin:0 0 12px 0; font-size:17px; color:#444444;">
                    Role: 
                    <strong th:text="${role}" style="color:#1f2a44; font-weight:600;">MEMBER</strong>
                </p>
                <p style="margin:0 0 32px 0; font-size:17px; color:#444444;">
                    Added by: 
                    <strong th:text="${fullname}" style="color:#1f2a44; font-weight:600;">Project Manager</strong>
                </p>
                <p style="margin:0;">
                    <a th:href="${projectUrl}" 
                       style="background-color:#00a3ff; color:#ffffff; text-decoration:none; font-size:17px; font-weight:600; padding:15px 34px; border-radius:6px; display:inline-block; box-shadow:0 3px 8px rgba(0,163,255,0.3);">
                        Open project
                    </a>
                </p>
            </td>
        </tr>
    </table>
    <p style="margin:25px auto 0; max-width:600px; text-align:center; font-size:13px; color:#888888;">
        This is an automated invitation from your project management system.
    </p>
</body>
</html>$$, 
     TRUE, 2, NOW(), NOW()),

    -- 2. SYSTEM_ANNOUNCEMENT
    ('a1b2c3d4-e5f6-7890-abcd-1234567890ab', 
     'SYSTEM_ANNOUNCEMENT', 
     'System Announcement', 
     $$<!DOCTYPE html>
<html lang="en" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8" />
    <title>Announcement</title>
</head>
<body style="margin:0; padding:40px 20px; background-color:#f4f7fa; font-family:'Helvetica Neue', Helvetica, Arial, sans-serif; line-height:1.6; color:#333333;">
    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:600px; margin:0 auto; background-color:#ffffff; border-radius:8px; box-shadow:0 4px 15px rgba(0,0,0,0.08); overflow:hidden;">
        <tr>
            <td style="padding:40px 35px 40px 35px;">
                <h2 style="margin:0 0 30px 0; font-size:28px; font-weight:700; color:#1f2a44; text-align:center; border-bottom:3px solid #00a3ff; padding-bottom:18px;">
                    System Announcement
                </h2>
                <p th:text="${message}" 
                   style="margin:0; font-size:17px; color:#444444; line-height:1.65; white-space:pre-wrap;">
                    Message
                </p>
            </td>
        </tr>
    </table>
    <p style="margin:25px auto 0; max-width:600px; text-align:center; font-size:13px; color:#888888;">
        This is an automated system announcement.
    </p>
</body>
</html>$$, 
     TRUE, 2, NOW(), NOW()),

    -- 3. REGISTRATION
    ('e5f67890-1234-5678-90ab-cdef12345678', 
     'REGISTRATION', 
     'Welcome! Your account has been created successfully', 
     $$<!DOCTYPE html>
<html lang="en" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8" />
    <title>Account Created</title>
</head>
<body style="margin:0; padding:40px 20px; background-color:#f4f7fa; font-family:'Helvetica Neue', Helvetica, Arial, sans-serif; line-height:1.5; color:#333333;">
    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:600px; margin:0 auto; background-color:#ffffff; border-radius:8px; box-shadow:0 4px 12px rgba(0,0,0,0.08); overflow:hidden;">
        <tr>
            <td style="padding:40px 35px 35px 35px;">
                <h2 style="margin:0 0 28px 0; font-size:28px; font-weight:600; color:#1f2a44;">
                    Hello <span th:text="${fullName}" style="color:#1f2a44;">User</span>,
                </h2>
                <p style="margin:0 0 24px 0; font-size:17px; color:#444444;">
                    Your account has been created successfully.
                </p>
                <p style="margin:0 0 12px 0; font-size:17px; color:#444444;">
                    Username: <strong th:text="${username}" style="color:#1f2a44; font-weight:600;">username</strong>
                </p>
                <p style="margin:0 0 12px 0; font-size:17px; color:#444444;">
                    Email: <strong th:text="${email}" style="color:#1f2a44; font-weight:600;">user@example.com</strong>
                </p>
                <p style="margin:0 0 24px 0; font-size:17px; color:#444444;">
                    Temporary password: 
                    <strong th:text="${temporaryPassword}" style="color:#1f2a44; font-weight:600; background:#fff3cd; padding:2px 6px; border-radius:3px;">temp</strong>
                </p>
                <p style="margin:0;">
                    <a th:href="${changePasswordUrl}" 
                       style="background-color:#00a3ff; color:#ffffff; text-decoration:none; font-size:17px; font-weight:600; padding:15px 34px; border-radius:6px; display:inline-block; box-shadow:0 3px 8px rgba(0,163,255,0.3);">
                        Update your password now
                    </a>
                </p>
            </td>
        </tr>
    </table>
    <p style="margin:25px auto 0; max-width:600px; text-align:center; font-size:13px; color:#888888;">
        This is an automated message from your project management system.
    </p>
</body>
</html>$$, 
     TRUE, 2, NOW(), NOW()),

    -- 4. TASK_ASSIGNMENT
    ('f6789012-3456-7890-abcd-ef1234567890', 
     'TASK_ASSIGNMENT', 
     'You have been assigned a new task', 
     $$<!DOCTYPE html>
<html lang="en" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8" />
    <title>Task Assignment</title>
</head>
<body style="margin:0; padding:40px 20px; background-color:#f4f7fa; font-family:'Helvetica Neue', Helvetica, Arial, sans-serif; line-height:1.5; color:#333333;">
    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:600px; margin:0 auto; background-color:#ffffff; border-radius:8px; box-shadow:0 4px 12px rgba(0,0,0,0.08); overflow:hidden;">
        <tr>
            <td style="padding:40px 35px 35px 35px;">
                <h2 style="margin:0 0 28px 0; font-size:28px; font-weight:600; color:#1f2a44;">
                    Hello <span th:text="${memberName}" style="color:#1f2a44;">Member</span>,
                </h2>
                <p style="margin:0 0 20px 0; font-size:17px; color:#444444;">
                    You are assigned to task 
                    <strong th:text="${taskName}" style="color:#1f2a44; font-weight:600;">Task</strong>.
                </p>
                <p style="margin:0 0 12px 0; font-size:17px; color:#444444;">
                    Project: <span th:text="${projectName}" style="color:#1f2a44; font-weight:600;">Project</span>
                </p>
                <p style="margin:0 0 12px 0; font-size:17px; color:#444444;">
                    Due date: <span th:text="${dueDate}" style="color:#1f2a44; font-weight:600;">N/A</span>
                </p>
                <p style="margin:0 0 24px 0; font-size:17px; color:#444444; line-height:1.6;">
                    Description: <span th:text="${taskDescription}" style="color:#1f2a44;">Description</span>
                </p>
                <p style="margin:0;">
                    <a th:href="${taskUrl}" 
                       style="background-color:#00a3ff; color:#ffffff; text-decoration:none; font-size:17px; font-weight:600; padding:15px 34px; border-radius:6px; display:inline-block; box-shadow:0 3px 8px rgba(0,163,255,0.3);">
                        View task
                    </a>
                </p>
            </td>
        </tr>
    </table>
    <p style="margin:25px auto 0; max-width:600px; text-align:center; font-size:13px; color:#888888;">
        This is an automated notification from your project management system.
    </p>
</body>
</html>$$, 
     TRUE, 2, NOW(), NOW()),

    -- 5. TASK_STATUS_UPDATE
    ('78901234-5678-90ab-cdef-1234567890ab', 
     'TASK_STATUS_UPDATE', 
     'Task status has been updated', 
     $$<!DOCTYPE html>
<html lang="en" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8" />
    <title>Task Status Updated</title>
</head>
<body style="margin:0; padding:40px 20px; background-color:#f4f7fa; font-family:'Helvetica Neue', Helvetica, Arial, sans-serif; line-height:1.5; color:#333333;">
    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="max-width:600px; margin:0 auto; background-color:#ffffff; border-radius:8px; box-shadow:0 4px 12px rgba(0,0,0,0.08); overflow:hidden;">
        <tr>
            <td style="padding:40px 35px 35px 35px;">
                <h2 style="margin:0 0 28px 0; font-size:28px; font-weight:600; color:#1f2a44;">
                    Hello <span th:text="${pmName}" style="color:#1f2a44;">Project Manager</span>,
                </h2>
                <p style="margin:0 0 20px 0; font-size:17px; color:#444444;">
                    <span th:text="${memberName}" style="color:#1f2a44; font-weight:600;">Member</span> updated task 
                    <strong th:text="${taskName}" style="color:#1f2a44; font-weight:600;">Task</strong>.
                </p>
                <p style="margin:0 0 12px 0; font-size:17px; color:#444444;">
                    From: <span th:text="${oldStatus}" style="color:#1f2a44; font-weight:600;">N/A</span>
                </p>
                <p style="margin:0 0 12px 0; font-size:17px; color:#444444;">
                    To: <span th:text="${newStatus}" style="color:#1f2a44; font-weight:600;">N/A</span>
                </p>
                <p style="margin:0 0 24px 0; font-size:17px; color:#444444;">
                    At: <span th:text="${updateTime}" style="color:#1f2a44; font-weight:600;">time</span>
                </p>
                <p style="margin:0;">
                    <a th:href="${projectDashboardUrl}" 
                       style="background-color:#00a3ff; color:#ffffff; text-decoration:none; font-size:17px; font-weight:600; padding:15px 34px; border-radius:6px; display:inline-block; box-shadow:0 3px 8px rgba(0,163,255,0.3);">
                        Open project dashboard
                    </a>
                </p>
            </td>
        </tr>
    </table>
    <p style="margin:25px auto 0; max-width:600px; text-align:center; font-size:13px; color:#888888;">
        This is an automated notification from your project management system.
    </p>
</body>
</html>$$, 
     TRUE, 2, NOW(), NOW());