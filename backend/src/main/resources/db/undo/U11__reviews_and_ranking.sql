-- Reverts db/migration/V11__reviews_and_ranking.sql
-- Flyway Community does not run undo scripts, so run these by hand, newest first:
--   docker exec -i wanderly-db psql -U wanderly -d wanderly_db < src/main/resources/db/undo/U11__reviews_and_ranking.sql

BEGIN;

DROP TABLE IF EXISTS ranking_events;
DROP TABLE IF EXISTS review_reports;
DROP TABLE IF EXISTS reviews;

DELETE FROM flyway_schema_history WHERE version = '11';

COMMIT;
