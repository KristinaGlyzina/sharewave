-- Protect from two approved overlapping bookings for the same item.
-- Uses an EXCLUDE constraint (PostgreSQL) so the DB becomes the source of truth for race conditions.
-- Note: requires btree_gist extension.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Only for APPROVED bookings: forbid overlapping time ranges for the same item.
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'booking_no_overlap_approved'
  ) THEN
    ALTER TABLE bookings
      ADD CONSTRAINT booking_no_overlap_approved
      EXCLUDE USING gist (
        item_id WITH =,
        tsrange(start_at, end_at, '[)') WITH &&
      )
      WHERE (status = 'APPROVED');
  END IF;
END $$;
