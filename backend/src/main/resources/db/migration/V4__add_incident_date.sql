ALTER TABLE incident_records ADD COLUMN incident_date DATE;
UPDATE incident_records SET incident_date = CAST(recorded_at AS DATE) WHERE incident_date IS NULL;
ALTER TABLE incident_records ALTER COLUMN incident_date SET NOT NULL;
CREATE INDEX idx_incidents_assignment_date ON incident_records (teaching_assignment_id, incident_date);
