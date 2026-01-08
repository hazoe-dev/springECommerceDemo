ALTER TABLE product
    ADD COLUMN search_vector tsvector
        GENERATED ALWAYS AS (
            to_tsvector('simple', coalesce(name,'') || ' ' || coalesce(description,'') || ' ' || coalesce(brand,'') || ' ' || coalesce(category,''))
            ) STORED;

CREATE TRIGGER tsvectorupdate
    BEFORE INSERT OR UPDATE
    ON product
    FOR EACH ROW
EXECUTE FUNCTION
    tsvector_update_trigger(search_vector, 'english', name, description);

DROP TRIGGER IF EXISTS tsvectorupdate ON product;


SELECT
    trigger_name,
    event_manipulation,
    action_timing,
    action_statement
FROM information_schema.triggers
WHERE event_object_table = 'product';

ALTER TABLE product DROP COLUMN search_vector;

ALTER TABLE product
    ADD COLUMN search_vector tsvector
        GENERATED ALWAYS AS (
            to_tsvector(
                    'english',
                    coalesce(name,'') || ' ' ||
                    coalesce(description,'') || ' ' ||
                    coalesce(brand,'') || ' ' ||
                    coalesce(category,'')
            )
            ) STORED;
