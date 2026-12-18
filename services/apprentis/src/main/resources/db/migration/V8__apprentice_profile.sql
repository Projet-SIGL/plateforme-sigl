-- Skills and technologies the apprentice declares in their profile (P02), in the order entered.
CREATE TABLE apprentice_skill (
    apprentice_id UUID NOT NULL REFERENCES apprentice (id),
    position INT NOT NULL,
    label VARCHAR(100) NOT NULL,
    PRIMARY KEY (apprentice_id, position)
);

CREATE TABLE apprentice_technology (
    apprentice_id UUID NOT NULL REFERENCES apprentice (id),
    position INT NOT NULL,
    label VARCHAR(100) NOT NULL,
    PRIMARY KEY (apprentice_id, position)
);
