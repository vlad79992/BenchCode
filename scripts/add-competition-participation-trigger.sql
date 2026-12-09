-- Enrolls every user registered in the auth database into a fixed
-- competition stored in the competitions database.
--
-- Run against the auth database:
--   psql "host=... port=... dbname=authdb user=... password=..." \
--     -v competitions_dsn="host=... port=... dbname=competitionsdb user=... password=..." \
--     -v competition_id=7H9XP8 \
--     -f scripts/add-competition-participation-trigger.sql
--
-- The competitions DSN is stored in the auth database settings and used
-- by the trigger through dblink. The script is idempotent: it recreates
-- the function and trigger and inserts missing participations for users
-- that already exist.

\set ON_ERROR_STOP on

CREATE EXTENSION IF NOT EXISTS dblink;

SELECT format(
    'ALTER DATABASE %I SET benchcode.competitions_dsn = %L',
    current_database(),
    :'competitions_dsn'
) \gexec

SELECT format(
    'ALTER DATABASE %I SET benchcode.auto_competition_id = %L',
    current_database(),
    :'competition_id'
) \gexec

SELECT set_config('benchcode.competitions_dsn', :'competitions_dsn', false);
SELECT set_config('benchcode.auto_competition_id', :'competition_id', false);

CREATE OR REPLACE FUNCTION add_user_to_auto_competition()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    competition_id text := current_setting('benchcode.auto_competition_id', true);
    dsn text := current_setting('benchcode.competitions_dsn', true);
BEGIN
    IF competition_id IS NULL OR dsn IS NULL THEN
        RETURN NEW;
    END IF;

    PERFORM dblink_exec(
        dsn,
        format(
            'INSERT INTO "Participations" ("Id", "CompetitionId", "UserId", "Permission", "IsHidden") VALUES (gen_random_uuid(), %L, %L, 1, false) ON CONFLICT ("CompetitionId", "UserId") DO NOTHING',
            competition_id, NEW."Id"
        )
    );
    RETURN NEW;
EXCEPTION WHEN OTHERS THEN
    RAISE WARNING 'Could not add user % to competition %: %', NEW."Id", competition_id, SQLERRM;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS add_user_to_auto_competition ON "AspNetUsers";
CREATE TRIGGER add_user_to_auto_competition
AFTER INSERT ON "AspNetUsers"
FOR EACH ROW
EXECUTE FUNCTION add_user_to_auto_competition();

DO $$
DECLARE
    competition_id text := current_setting('benchcode.auto_competition_id');
    dsn text := current_setting('benchcode.competitions_dsn');
    user_id text;
BEGIN
    FOR user_id IN SELECT "Id" FROM "AspNetUsers" LOOP
        PERFORM dblink_exec(
            dsn,
            format(
                'INSERT INTO "Participations" ("Id", "CompetitionId", "UserId", "Permission", "IsHidden") VALUES (gen_random_uuid(), %L, %L, 1, false) ON CONFLICT ("CompetitionId", "UserId") DO NOTHING',
                competition_id, user_id
            )
        );
    END LOOP;
END $$;
