ALTER TABLE project
    ADD COLUMN description      TEXT,
    ADD COLUMN client           VARCHAR(200),
    ADD COLUMN start_date       DATE,
    ADD COLUMN end_date         DATE,
    ADD COLUMN visibility_level VARCHAR(20);

ALTER TABLE project
    ALTER COLUMN description SET NOT NULL,
    ALTER COLUMN client SET NOT NULL,
    ALTER COLUMN start_date SET NOT NULL,
    ALTER COLUMN end_date SET NOT NULL,
    ALTER COLUMN visibility_level SET NOT NULL,
    ADD CONSTRAINT project_dates_check CHECK (end_date >= start_date);

CREATE UNIQUE INDEX project_name_unique ON project (lower(name));
