-- LifeOS V1.0 Core Schema (12 Tables, MySQL 8 & H2 MySQL-Mode Compatible)

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(120) NULL,
    password_hash VARCHAR(255) NULL,
    nickname VARCHAR(60) NOT NULL,
    avatar_url VARCHAR(255) NULL,
    bio VARCHAR(300) NULL,
    is_guest BOOLEAN NOT NULL DEFAULT FALSE,
    token_version INT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE user_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    theme_mode VARCHAR(20) NOT NULL DEFAULT 'SYSTEM',
    focus_default_min INT NOT NULL DEFAULT 25,
    short_break_min INT NOT NULL DEFAULT 5,
    long_break_min INT NOT NULL DEFAULT 15,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_user_settings_user UNIQUE (user_id)
);

CREATE TABLE task_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(40) NOT NULL,
    color VARCHAR(20) NOT NULL DEFAULT '#3B82F6',
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL
);
CREATE INDEX idx_task_categories_user ON task_categories (user_id, sort_order);

CREATE TABLE goals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    description TEXT NULL,
    category VARCHAR(40) NULL,
    start_date DATE NULL,
    target_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
CREATE INDEX idx_goals_user_status ON goals (user_id, status);

CREATE TABLE goal_milestones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    goal_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    description TEXT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    start_date DATE NULL,
    due_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
CREATE INDEX idx_milestones_goal ON goal_milestones (goal_id, sort_order);
CREATE INDEX idx_milestones_user ON goal_milestones (user_id);

CREATE TABLE tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    category_id BIGINT NULL,
    milestone_id BIGINT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(20) NOT NULL DEFAULT 'TODO',
    start_date DATE NULL,
    due_date DATE NULL,
    estimated_min INT NULL,
    completed_at DATETIME NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
CREATE INDEX idx_tasks_user_due_status ON tasks (user_id, due_date, status);
CREATE INDEX idx_tasks_user_milestone ON tasks (user_id, milestone_id, status);
CREATE INDEX idx_tasks_user_category ON tasks (user_id, category_id);

CREATE TABLE task_checklist_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    item_name VARCHAR(120) NOT NULL,
    location_hint VARCHAR(160) NULL,
    is_checked BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL
);
CREATE INDEX idx_task_checklist_task ON task_checklist_items (task_id, sort_order);
CREATE INDEX idx_task_checklist_user ON task_checklist_items (user_id);

CREATE TABLE checklist_templates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(80) NOT NULL,
    items_json TEXT NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
CREATE INDEX idx_checklist_tpl_user ON checklist_templates (user_id, sort_order);

CREATE TABLE focus_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    task_id BIGINT NULL,
    status VARCHAR(20) NOT NULL,
    planned_sec INT NOT NULL,
    accumulated_sec INT NOT NULL DEFAULT 0,
    started_at DATETIME NOT NULL,
    last_resumed_at DATETIME NULL,
    paused_at DATETIME NULL,
    ended_at DATETIME NULL,
    created_at DATETIME NOT NULL
);
CREATE INDEX idx_focus_user_status ON focus_records (user_id, status);
CREATE INDEX idx_focus_user_started ON focus_records (user_id, started_at);

CREATE TABLE habits (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(300) NULL,
    category VARCHAR(40) NULL,
    icon VARCHAR(40) NOT NULL DEFAULT 'sparkles',
    color VARCHAR(20) NOT NULL DEFAULT '#10B981',
    freq_type VARCHAR(20) NOT NULL DEFAULT 'DAILY',
    freq_days VARCHAR(30) NULL,
    daily_target INT NOT NULL DEFAULT 1,
    start_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    deleted_at DATETIME NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);
CREATE INDEX idx_habits_user_status ON habits (user_id, status, deleted_at);

CREATE TABLE habit_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    habit_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    checkin_date DATE NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT uk_habit_record_day UNIQUE (habit_id, checkin_date)
);
CREATE INDEX idx_habit_records_user_date ON habit_records (user_id, checkin_date);

CREATE TABLE journals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    journal_date DATE NOT NULL,
    title VARCHAR(160) NULL,
    content_html TEXT NULL,
    gains TEXT NULL,
    shortcomings TEXT NULL,
    tomorrow_plan TEXT NULL,
    mood VARCHAR(20) NOT NULL DEFAULT 'CALM',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT uk_journal_user_date UNIQUE (user_id, journal_date)
);
CREATE INDEX idx_journals_user_date ON journals (user_id, journal_date);
