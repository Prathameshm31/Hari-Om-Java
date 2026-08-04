-- Hari Om Enterprises - Admin User Creation
-- ==========================================
-- Creates the first ADMIN user if it does not already exist.
-- Default admin password: Admin@123  (stored as BCrypt hash)
--
-- The users table already contains a `role` column (enum ADMIN/USER);
-- existing non-admin users retain role = USER.

INSERT IGNORE INTO users (full_name, email, mobile_number, password, role, is_active)
VALUES ('Admin', 'prathameshmangaonkar948@gmail.com', '0000000000',
       '$2a$10$NTJevFkgZYHKlUiM5N81de0gEIVOKzSRC8jCYdm79tfxu6snzLeAq',
       'ADMIN', true);
