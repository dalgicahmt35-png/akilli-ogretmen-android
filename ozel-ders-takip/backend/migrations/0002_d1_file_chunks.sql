-- Store private file bytes in D1 so the project does not require an R2 subscription.
CREATE TABLE IF NOT EXISTS file_chunks (
 file_id TEXT NOT NULL REFERENCES file_assets(id) ON DELETE CASCADE,
 chunk_index INTEGER NOT NULL,
 chunk_data TEXT NOT NULL,
 PRIMARY KEY(file_id, chunk_index)
);
