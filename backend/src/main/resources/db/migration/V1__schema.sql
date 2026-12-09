-- Schema is versioned with Flyway. Never edit an applied migration; add a new V{n}__*.sql instead.

CREATE TABLE employee (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name             VARCHAR(100) NOT NULL,
    email                 VARCHAR(150) NOT NULL,
    username              VARCHAR(50)  NOT NULL,
    password_hash         VARCHAR(100) NOT NULL,
    role                  VARCHAR(20)  NOT NULL,
    designation           VARCHAR(100),
    manager_id            BIGINT,
    must_change_password  BOOLEAN      NOT NULL DEFAULT FALSE,
    active                BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_login_attempts INT          NOT NULL DEFAULT 0,
    locked_until          TIMESTAMP WITH TIME ZONE,
    joined_on             DATE         NOT NULL,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at            TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by            VARCHAR(50),
    version               BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_employee_username UNIQUE (username),
    CONSTRAINT uk_employee_email UNIQUE (email),
    CONSTRAINT fk_employee_manager FOREIGN KEY (manager_id) REFERENCES employee (id),
    CONSTRAINT ck_employee_role CHECK (role IN ('EMPLOYEE', 'MANAGER', 'ADMIN'))
);
CREATE INDEX idx_employee_manager ON employee (manager_id);

CREATE TABLE leave_balance (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT        NOT NULL,
    leave_type  VARCHAR(20)   NOT NULL,
    balance     DECIMAL(6, 1) NOT NULL DEFAULT 0,
    version     BIGINT        NOT NULL DEFAULT 0,  -- optimistic locking
    CONSTRAINT fk_balance_employee FOREIGN KEY (employee_id) REFERENCES employee (id),
    CONSTRAINT uk_balance_employee_type UNIQUE (employee_id, leave_type),
    CONSTRAINT ck_balance_non_negative CHECK (balance >= 0)
);

CREATE TABLE leave_request (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id  BIGINT        NOT NULL,
    leave_type   VARCHAR(20)   NOT NULL,
    start_date   DATE          NOT NULL,
    end_date     DATE          NOT NULL,
    half_day     BOOLEAN       NOT NULL DEFAULT FALSE,
    days         DECIMAL(6, 1) NOT NULL,
    reason       VARCHAR(500)  NOT NULL,
    status       VARCHAR(30)   NOT NULL,
    approver_id  BIGINT,
    remarks      VARCHAR(500),
    decided_at   TIMESTAMP WITH TIME ZONE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by   VARCHAR(50),
    version      BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_leave_employee FOREIGN KEY (employee_id) REFERENCES employee (id),
    CONSTRAINT fk_leave_approver FOREIGN KEY (approver_id) REFERENCES employee (id),
    CONSTRAINT ck_leave_dates CHECK (end_date >= start_date)
);
CREATE INDEX idx_leave_employee_status ON leave_request (employee_id, status);
CREATE INDEX idx_leave_dates ON leave_request (start_date, end_date);

-- Append-only ledger: every balance change is recorded (audit trail / "bank statement").
CREATE TABLE balance_transaction (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id      BIGINT        NOT NULL,
    leave_type       VARCHAR(20)   NOT NULL,
    amount           DECIMAL(6, 1) NOT NULL,
    balance_after    DECIMAL(6, 1) NOT NULL,
    type             VARCHAR(30)   NOT NULL,
    note             VARCHAR(300),
    leave_request_id BIGINT,
    performed_by_id  BIGINT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_txn_employee FOREIGN KEY (employee_id) REFERENCES employee (id),
    CONSTRAINT fk_txn_leave FOREIGN KEY (leave_request_id) REFERENCES leave_request (id),
    CONSTRAINT fk_txn_performed_by FOREIGN KEY (performed_by_id) REFERENCES employee (id)
);
CREATE INDEX idx_txn_employee ON balance_transaction (employee_id, created_at);

CREATE TABLE holiday (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    holiday_date DATE         NOT NULL,
    name    VARCHAR(100) NOT NULL,
    CONSTRAINT uk_holiday_day UNIQUE (holiday_date)
);

-- Records scheduled job executions. The unique key makes the monthly accrual idempotent:
-- even if the job fires twice (restart, 2 instances) the second insert fails and nothing is credited twice.
CREATE TABLE job_run (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_name  VARCHAR(50) NOT NULL,
    period    VARCHAR(20) NOT NULL,
    ran_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    details   VARCHAR(300),
    CONSTRAINT uk_job_run UNIQUE (job_name, period)
);

CREATE TABLE notification (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_id BIGINT       NOT NULL,
    title        VARCHAR(150) NOT NULL,
    message      VARCHAR(500) NOT NULL,
    link         VARCHAR(200),
    is_read      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_notification_recipient FOREIGN KEY (recipient_id) REFERENCES employee (id)
);
CREATE INDEX idx_notification_recipient ON notification (recipient_id, is_read);
