-- The contacts table only exists on unmerged branches, so it holds no rows yet.
ALTER TABLE school_contact ADD COLUMN user_id UUID NOT NULL UNIQUE;
ALTER TABLE school_contact ADD COLUMN position VARCHAR(30) NOT NULL
    CHECK (position IN ('WORK_STUDY_MANAGER', 'ACADEMIC_TUTOR', 'REGISTRAR'));
