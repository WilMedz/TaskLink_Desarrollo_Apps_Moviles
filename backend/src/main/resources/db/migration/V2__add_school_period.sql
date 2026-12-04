ALTER TABLE school_sections ADD COLUMN IF NOT EXISTS school_period VARCHAR(32);
UPDATE school_sections
SET school_period = CAST(school_year AS VARCHAR(32))
WHERE school_period IS NULL OR TRIM(school_period) = '';

ALTER TABLE school_sections ALTER COLUMN school_period SET NOT NULL;
ALTER TABLE school_sections
    ADD CONSTRAINT IF NOT EXISTS uk_school_section_year_period_grade_name
    UNIQUE (school_year, school_period, grade_key, name_key);
ALTER TABLE school_sections DROP CONSTRAINT IF EXISTS uk_school_section_year_grade_name;
