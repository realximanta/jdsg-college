-- Separate v3 database: never apply to the legacy web portal's storage.
CREATE TABLE challenges (digest TEXT PRIMARY KEY, expires INTEGER NOT NULL);
CREATE INDEX challenges_expiry ON challenges(expires);
CREATE TABLE accounts (
 id TEXT PRIMARY KEY, google_sub TEXT NOT NULL UNIQUE, email TEXT NOT NULL,
 display_name TEXT NOT NULL DEFAULT '', requested_role TEXT NOT NULL DEFAULT 'student' CHECK(requested_role IN ('student','teacher')),
 verification TEXT NOT NULL DEFAULT 'unverified' CHECK(verification IN ('unverified','pending','verified','rejected')),
 course TEXT NOT NULL DEFAULT '', department TEXT NOT NULL DEFAULT '', review_revision INTEGER NOT NULL DEFAULT 0, avatar_key TEXT
);
CREATE TABLE sessions (digest TEXT PRIMARY KEY, account_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE, expires INTEGER NOT NULL);
CREATE INDEX session_owner ON sessions(account_id);
CREATE INDEX session_expiry ON sessions(expires);

-- Keep a durable record of private objects that must be removed when superseded or deleted.
CREATE TABLE retired_avatars (object_key TEXT PRIMARY KEY);
CREATE TRIGGER retire_deleted_avatar AFTER DELETE ON accounts WHEN OLD.avatar_key IS NOT NULL
 BEGIN INSERT OR IGNORE INTO retired_avatars(object_key) VALUES(OLD.avatar_key); END;
CREATE TRIGGER retire_replaced_avatar AFTER UPDATE OF avatar_key ON accounts
 WHEN OLD.avatar_key IS NOT NULL AND OLD.avatar_key IS NOT NEW.avatar_key
 BEGIN INSERT OR IGNORE INTO retired_avatars(object_key) VALUES(OLD.avatar_key); END;
