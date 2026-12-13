CREATE TABLE milestone (
    id         UUID PRIMARY KEY,
    project_id UUID         NOT NULL REFERENCES project (id),
    label      VARCHAR(200) NOT NULL,
    due_date   DATE         NOT NULL,
    reached_at DATE
);

CREATE INDEX milestone_project_idx ON milestone (project_id, due_date);

-- Rule R2: a CHECK cannot read the project table, so a trigger guards the project dates.
CREATE FUNCTION milestone_within_project() RETURNS trigger AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM project p
        WHERE p.id = NEW.project_id
          AND NEW.due_date BETWEEN p.start_date AND p.end_date
    ) THEN
        RAISE EXCEPTION 'milestone % is outside the dates of project % (R2)', NEW.id, NEW.project_id
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER milestone_within_project_check
    BEFORE INSERT OR UPDATE OF due_date, project_id ON milestone
    FOR EACH ROW EXECUTE FUNCTION milestone_within_project();
