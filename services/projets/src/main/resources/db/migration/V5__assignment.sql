-- Assignment of an apprentice to a project (story C06). V2 to V4 are taken by the
-- project details, milestones and authorized users of #131 to #133.
CREATE TABLE assignment (
    id              UUID PRIMARY KEY,
    project_id      UUID         NOT NULL REFERENCES project (id),
    -- Id of the apprentice file (Apprentice.id in the Apprentis service), not the
    -- Keycloak account: the account is Apprentice.userId (PPO decision on #172).
    apprentice_id   UUID         NOT NULL,
    role            VARCHAR(100) NOT NULL,
    assignment_rate INTEGER      NOT NULL CHECK (assignment_rate > 0 AND assignment_rate <= 100),
    start_date      DATE         NOT NULL,
    end_date        DATE         NOT NULL,
    status          VARCHAR(20)  NOT NULL
        CHECK (status IN ('PROPOSED', 'VALIDATED', 'REJECTED', 'ENDED')),
    CHECK (start_date <= end_date)
);

-- R1 reads the assignments of one apprentice that overlap a period.
CREATE INDEX assignment_apprentice_period ON assignment (apprentice_id, start_date, end_date);
