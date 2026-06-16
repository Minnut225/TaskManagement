-- =========================================================================
-- 1. EXTENSION
-- =========================================================================
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- =========================================================================
-- 2. XÓA BẢNG CŨ (CASCADE)
-- =========================================================================
DROP TABLE IF EXISTS "system_logs" CASCADE;
DROP TABLE IF EXISTS "email_logs" CASCADE;
DROP TABLE IF EXISTS "email_templates" CASCADE;
DROP TABLE IF EXISTS "comments" CASCADE;
DROP TABLE IF EXISTS "task_labels" CASCADE;
DROP TABLE IF EXISTS "labels" CASCADE;
DROP TABLE IF EXISTS "task_assignments" CASCADE;
DROP TABLE IF EXISTS "tasks" CASCADE;
DROP TABLE IF EXISTS "project_members" CASCADE;
DROP TABLE IF EXISTS "projects" CASCADE;
DROP TABLE IF EXISTS "users" CASCADE;

-- =========================================================================
-- 3. TẠO CẤU TRÚC BẢNG
-- =========================================================================

-- 1. Bảng users
CREATE TABLE "users" (
  "id" uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  "fullname" varchar(255) NOT NULL,
  "email" varchar(255) UNIQUE NOT NULL,
  "phone" varchar(20),
  "username" varchar(50) UNIQUE NOT NULL,
  "password" varchar(255) NOT NULL,
  "status" varchar(20) NOT NULL DEFAULT 'INACTIVATE' CHECK (status IN ('INACTIVATE', 'ACTIVATE', 'LOCKED')),
  "role" varchar(20) NOT NULL CHECK (role IN ('ADMIN', 'USER')),
  "created_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "updated_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "deleted_at" timestamptz DEFAULT NULL
);

-- 2. Bảng projects (Tạo trước project_roles)
CREATE TABLE "projects" (
  "id" uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  "name" varchar(255) NOT NULL,
  "description" text,
  "status" varchar(20) NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'IN_PROGRESS', 'DONE')),
  "created_by" uuid NOT NULL REFERENCES "users" ("id"),
  "created_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "updated_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "deleted_at" timestamptz DEFAULT NULL
);

CREATE UNIQUE INDEX idx_projects_name_created_by 
ON projects (name, created_by) 
WHERE deleted_at IS NULL;

-- 3. Bảng project_members
CREATE TABLE "project_members" (
  "id" uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  "project_id" uuid NOT NULL REFERENCES "projects" ("id") ON DELETE CASCADE,
  "user_id" uuid NOT NULL REFERENCES "users" ("id") ON DELETE CASCADE,
  "role" varchar(20) NOT NULL CHECK (role IN ('PROJECT_MANAGER', 'MEMBER')),
  "joined_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "deleted_at" timestamptz DEFAULT NULL
);

-- 4. Bảng tasks
CREATE TABLE "tasks" (
  "id" uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  "project_id" uuid NOT NULL REFERENCES "projects" ("id") ON DELETE CASCADE,
  "parent_task_id" uuid REFERENCES "tasks" ("id") ON DELETE CASCADE,
  "title" varchar(255) NOT NULL,
  "description" text,
  "priority" varchar(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
  "status" varchar(20) NOT NULL DEFAULT 'TODO' CHECK (status IN ('TODO', 'IN_PROGRESS', 'REVIEW', 'DONE', 'CANCELLED')),
  "start_date" timestamptz NOT NULL,
  "due_date" timestamptz CHECK (due_date >= start_date),
  "estimated_effort_minutes" integer CHECK (estimated_effort_minutes >= 0),
  "actual_effort_minutes" integer CHECK (actual_effort_minutes >= 0),
  "created_by" uuid NOT NULL REFERENCES "users" ("id"),
  "updated_by" uuid REFERENCES "users" ("id"),
  "created_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "updated_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "deleted_at" timestamptz DEFAULT NULL
);

-- 5. Bảng task_assignments
CREATE TABLE "task_assignments" (
  "project_member_id" uuid NOT NULL REFERENCES "project_members" ("id") ON DELETE CASCADE,
  "task_id" uuid NOT NULL REFERENCES "tasks" ("id") ON DELETE CASCADE,
  PRIMARY KEY ("project_member_id", "task_id")
);

-- 6. Bảng labels
CREATE TABLE "labels" (
  "id" uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  "project_id" uuid NOT NULL REFERENCES "projects" ("id") ON DELETE CASCADE,
  "name" varchar(100) NOT NULL,
  "color_code" varchar(7) DEFAULT '#333333' CHECK (color_code ~ '^#[0-9a-fA-F]{6}$'),
  "created_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  UNIQUE ("project_id", "name")
);

-- 7. Bảng task_labels
CREATE TABLE "task_labels" (
  "task_id" uuid NOT NULL REFERENCES "tasks" ("id") ON DELETE CASCADE,
  "label_id" uuid NOT NULL REFERENCES "labels" ("id") ON DELETE CASCADE,
  PRIMARY KEY ("task_id", "label_id")
);

-- 8. Bảng comments
CREATE TABLE "comments" (
  "id" uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  "task_id" uuid NOT NULL REFERENCES "tasks" ("id") ON DELETE CASCADE,
  "project_member_id" uuid NOT NULL REFERENCES "project_members" ("id") ON DELETE CASCADE,
  "content" text NOT NULL,
  "created_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "updated_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "deleted_at" timestamptz DEFAULT NULL
);

-- 9. Bảng emails
CREATE TABLE "email_logs" (
  "id" uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  "recipient_email" varchar(255) NOT NULL,
  "email_type" varchar(100) NOT NULL,
  "subject" varchar(255) not null,
  "payload" jsonb not null,
  "template_id" uuid not null,
  "template_snapshot" text not null,
  "template_version" integer not null,
  "status" varchar(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SENT', 'FAILED', 'DEAD')),
  "retry_count" INTEGER DEFAULT 0,
  "max_retry" INTEGER DEFAULT 3,
  "next_retry_at" TIMESTAMPTZ,
  "last_attempt_at" TIMESTAMPTZ,
  "batch_id" uuid,
  "error_message" text,
  "created_at" timestamptz DEFAULT CURRENT_TIMESTAMP,
  "sent_at" timestamptz
);

-- 10. Bảng email templates
CREATE TABLE IF NOT EXISTS email_templates (
    id UUID NOT NULL,
    email_type VARCHAR(100) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    version INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

	PRIMARY KEY (id, version)
);

-- 11. Bảng system_logs
CREATE TABLE "system_logs" (
  "id" uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  "actor_id" uuid REFERENCES "users" ("id") ON DELETE SET NULL,
  "action_type" varchar(50) NOT NULL,
  "entity_type" varchar(50) NOT NULL,
  "entity_id" uuid NOT NULL,
  "old_data" text,
  "new_data" text,
  "description" text,
  "ip_address" varchar(50),
  "created_at" timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- =========================================================================
-- 4. INDEX TỐI ƯU HÓA
-- =========================================================================

-- Users
CREATE INDEX "idx_users_email" ON "users" ("email");
CREATE INDEX "idx_users_username" ON "users" ("username");
CREATE INDEX "idx_users_fullname" ON "users" ("fullname");

-- Project Members
CREATE INDEX "idx_pm_project_id" ON "project_members" ("project_id") WHERE "deleted_at" IS NULL;
CREATE INDEX "idx_pm_user_id" ON "project_members" ("user_id") WHERE "deleted_at" IS NULL;

-- Tasks
CREATE INDEX "idx_tasks_project_id" ON "tasks" ("project_id") WHERE "deleted_at" IS NULL;
CREATE INDEX "idx_tasks_parent_id" ON "tasks" ("parent_task_id") WHERE "deleted_at" IS NULL AND "parent_task_id" IS NOT NULL;
CREATE INDEX "idx_tasks_status" ON "tasks" ("status") WHERE "deleted_at" IS NULL;
CREATE INDEX "idx_tasks_due_date" ON "tasks" ("due_date") WHERE "deleted_at" IS NULL;
CREATE INDEX "idx_tasks_priority" ON "tasks" ("priority") WHERE "deleted_at" IS NULL;

-- Task Assignments
CREATE INDEX "idx_task_assignments_task_id" ON "task_assignments" ("task_id");

-- Task Labels
CREATE INDEX "idx_task_labels_label_id" ON "task_labels" ("label_id");

-- Comments
CREATE INDEX "idx_comments_task_id" ON "comments" ("task_id") WHERE "deleted_at" IS NULL;

-- Email Logs
CREATE INDEX "idx_emails_status" ON "email_logs" ("status");
CREATE INDEX "idx_emails_status_retry" ON "email_logs" ("status", "next_retry_at"))
CREATE INDEX "idx_emails_template" ON "email_logs" ("template_id", "template_version")

-- System Logs
CREATE INDEX "idx_syslogs_entity" ON "system_logs" ("entity_type", "entity_id");
CREATE INDEX "idx_syslogs_actor" ON "system_logs" ("actor_id");
CREATE INDEX "idx_syslogs_created_at" ON "system_logs" ("created_at" DESC);