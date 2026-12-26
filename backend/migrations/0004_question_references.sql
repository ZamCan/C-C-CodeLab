-- Additive, no data modification or exam activation. Apply only after production migration review.
CREATE TABLE IF NOT EXISTS question_references (
 question_id TEXT PRIMARY KEY REFERENCES questions(id),
 source_title TEXT NOT NULL,
 unit_id TEXT NOT NULL,
 page_from INTEGER NOT NULL CHECK(page_from>0),
 page_to INTEGER NOT NULL CHECK(page_to>=page_from),
 review_status TEXT NOT NULL DEFAULT 'draft' CHECK(review_status IN ('draft','reviewed','retired')),
 answer_explanation TEXT NOT NULL
);
