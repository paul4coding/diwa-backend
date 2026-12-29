-- ──────────────────────────────────────────────────────────────────
-- Répare les accents abîmés (« MÃ©canique » → « Mécanique ») dans une base
-- créée avec l'ancien init-db.sql. À lancer UNE fois, après une sauvegarde :
--
--   docker exec diwa-db pg_dump -U postgres DIWA_DB > sauvegarde.sql
--   docker exec -i diwa-db psql -U postgres -d DIWA_DB < docker/fix-accents.sql
--
-- Sans effet sur les textes déjà corrects. Tout est annulé en cas d'erreur.
-- ──────────────────────────────────────────────────────────────────
\set ON_ERROR_STOP on
BEGIN;

CREATE FUNCTION pg_temp.fix_accents(t text) RETURNS text LANGUAGE plpgsql AS $$
DECLARE
  -- Caractères Windows-1252 dont le code Unicode diffère de l'octet, et leurs octets
  special constant text := '€‚ƒ„…†‡ˆ‰Š‹ŒŽ‘’“”•–—˜™š›œžŸ';
  bytes constant text := '8082838485868788898a8b8c8e9192939495969798999a9b9c9e9f';
  hex text := '';
  c text;
  p int;
BEGIN
  IF t IS NULL OR t !~ '[ÃÂâ]' THEN RETURN t; END IF;
  FOREACH c IN ARRAY regexp_split_to_array(t, '') LOOP
    p := strpos(special, c);
    IF p > 0 THEN
      hex := hex || substr(bytes, p * 2 - 1, 2);
    ELSIF ascii(c) < 256 THEN
      hex := hex || lpad(to_hex(ascii(c)), 2, '0');
    ELSE
      RETURN t;
    END IF;
  END LOOP;
  RETURN convert_from(decode(hex, 'hex'), 'UTF8');
EXCEPTION WHEN character_not_in_repertoire OR untranslatable_character THEN
  RETURN t; -- texte déjà correct
END $$;

DO $$
DECLARE
  col record;
  n bigint;
BEGIN
  FOR col IN
    SELECT c.table_name, c.column_name
    FROM information_schema.columns c
    JOIN information_schema.tables t USING (table_schema, table_name)
    WHERE c.table_schema = 'public' AND t.table_type = 'BASE TABLE'
      AND c.data_type IN ('text', 'character varying')
      AND c.column_name NOT IN ('password', 'token')
  LOOP
    EXECUTE format('UPDATE public.%1$I SET %2$I = pg_temp.fix_accents(%2$I) WHERE %2$I IS DISTINCT FROM pg_temp.fix_accents(%2$I)',
                   col.table_name, col.column_name);
    GET DIAGNOSTICS n = ROW_COUNT;
    IF n > 0 THEN RAISE NOTICE '%.% : % ligne(s)', col.table_name, col.column_name, n; END IF;
  END LOOP;
END $$;

-- Au démarrage, le serveur avait recréé ces libellés avec les bons accents : on fusionne les doublons
CREATE TEMP TABLE doublon ON COMMIT DROP AS
  SELECT id, min(id) OVER (PARTITION BY lower(libelle)) AS garde FROM public.servicesav;
UPDATE public.rendez_vous r SET service_id = d.garde FROM doublon d WHERE r.service_id = d.id AND d.id <> d.garde;
DELETE FROM public.servicesav s USING doublon d WHERE s.id = d.id AND d.id <> d.garde;

CREATE TEMP TABLE doublon_cat ON COMMIT DROP AS
  SELECT id, min(id) OVER (PARTITION BY lower(libelle)) AS garde FROM public.categorie_piece;
UPDATE public.piece_detachee p SET categorie_id = d.garde FROM doublon_cat d WHERE p.categorie_id = d.id AND d.id <> d.garde;
DELETE FROM public.categorie_piece c USING doublon_cat d WHERE c.id = d.id AND d.id <> d.garde;

COMMIT;
