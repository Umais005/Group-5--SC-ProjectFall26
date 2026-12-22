-- Eco-Drive Platform - MySQL / MariaDB (XAMPP) schema. Run in phpMyAdmin > SQL, or: mysql -u root < ecodrive.sql
-- One table (or table pair) per screen function. Card data (number, expiry, CVV) is deliberately NOT stored.
DROP DATABASE IF EXISTS ecodrive;
CREATE DATABASE ecodrive CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE ecodrive;

-- Reference: neighborhoods (Sign Up, Join Group, Leader Board, Group Request)
CREATE TABLE areas (
    area_id       INT PRIMARY KEY,
    area_name     VARCHAR(30) NOT NULL UNIQUE,
    area_location VARCHAR(60) NOT NULL DEFAULT ''
) ENGINE=InnoDB;

-- Screens: Sign Up, Login, Dashboard
CREATE TABLE users (
    user_id        INT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(50) NOT NULL,
    email          VARCHAR(60) NULL UNIQUE,
    phone_no       VARCHAR(13) NULL UNIQUE,
    password_hash  CHAR(64)    NOT NULL,
    salt           CHAR(32)    NOT NULL,
    role           ENUM('User','Group Member','Team Member','Group Leader','Site Admin') NOT NULL DEFAULT 'User',
    team_name      VARCHAR(40) NULL,
    area_id        INT NULL,
    group_id       INT NULL,
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_user_name  CHECK (CHAR_LENGTH(name) >= 2),
    CONSTRAINT chk_user_email CHECK (email IS NULL OR email REGEXP '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$'),
    CONSTRAINT chk_user_phone CHECK (phone_no IS NULL OR phone_no REGEXP '^\\+92[0-9]{10}$'),
    CONSTRAINT chk_user_contact CHECK (email IS NOT NULL OR phone_no IS NOT NULL),
    CONSTRAINT fk_user_area FOREIGN KEY (area_id) REFERENCES areas(area_id)
) ENGINE=InnoDB;

-- Screens: Group Establishment Request (creates rows), Join Group, Leader Board
CREATE TABLE `groups` (
    group_id      INT PRIMARY KEY AUTO_INCREMENT,
    group_name    VARCHAR(50) NOT NULL,
    description   VARCHAR(300) NOT NULL DEFAULT '',
    group_status  ENUM('Active','Locked','Retired') NOT NULL DEFAULT 'Active',
    group_rank    INT NOT NULL DEFAULT 0,
    area_id       INT NOT NULL,
    leader_id     INT NULL,
    created_date  DATE NULL,
    locked_date   DATE NULL,
    lock_reason   VARCHAR(200) NOT NULL DEFAULT '',
    retired_date  DATE NULL,
    retire_reason VARCHAR(200) NOT NULL DEFAULT '',
    members_at_retirement INT NOT NULL DEFAULT 0,
    UNIQUE KEY uq_group_name_area (group_name, area_id),
    CONSTRAINT fk_group_area   FOREIGN KEY (area_id)   REFERENCES areas(area_id),
    CONSTRAINT fk_group_leader FOREIGN KEY (leader_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

ALTER TABLE users ADD CONSTRAINT fk_user_group FOREIGN KEY (group_id) REFERENCES `groups`(group_id);

-- Screens: Groups (My Groups, Join Group). A Group / Team Member can belong to several groups of ONE area.
-- users.group_id is the ACTIVE group (chosen in My Groups); this table lists every joined group.
CREATE TABLE group_members (
    user_id  INT NOT NULL,
    group_id INT NOT NULL,
    PRIMARY KEY (user_id, group_id),
    CONSTRAINT fk_gm_user  FOREIGN KEY (user_id)  REFERENCES users(user_id),
    CONSTRAINT fk_gm_group FOREIGN KEY (group_id) REFERENCES `groups`(group_id)
) ENGINE=InnoDB;

-- Screen: Group Establishment Request
CREATE TABLE group_requests (
    request_id     INT AUTO_INCREMENT PRIMARY KEY,
    requester_id   INT NOT NULL,
    group_name     VARCHAR(50) NOT NULL,
    area_id        INT NOT NULL,
    description    VARCHAR(300) NOT NULL,
    request_status ENUM('Submitted','Approved','Rejected') NOT NULL DEFAULT 'Submitted',
    request_date   DATE NOT NULL,
    approval_date  DATE NULL,
    created_group_id INT NULL,
    request_type   ENUM('Establishment','Unlock') NOT NULL DEFAULT 'Establishment',
    target_group_id INT NULL,
    decision_note  VARCHAR(300) NOT NULL DEFAULT '',
    CONSTRAINT chk_req_name CHECK (group_name REGEXP '^[A-Za-z0-9-]+( [A-Za-z0-9-]+)*$' AND CHAR_LENGTH(group_name) >= 3),
    CONSTRAINT chk_req_desc CHECK (CHAR_LENGTH(description) >= 10),
    CONSTRAINT chk_req_dates CHECK (approval_date IS NULL OR approval_date >= request_date),
    CONSTRAINT fk_req_user  FOREIGN KEY (requester_id) REFERENCES users(user_id),
    CONSTRAINT fk_req_area  FOREIGN KEY (area_id) REFERENCES areas(area_id),
    CONSTRAINT fk_req_group FOREIGN KEY (created_group_id) REFERENCES `groups`(group_id),
    CONSTRAINT fk_req_target FOREIGN KEY (target_group_id) REFERENCES `groups`(group_id)
) ENGINE=InnoDB;

-- Screen: Join Group (team applications when joining as Team Member)
CREATE TABLE team_applications (
    application_id  INT AUTO_INCREMENT PRIMARY KEY,
    applicant_id    INT NOT NULL,
    group_id        INT NOT NULL,
    team_name       ENUM('Plantation & Logistics Team','Media & Documentation Team','Community Outreach Team') NOT NULL,
    interview_date  DATE NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'Interview scheduled',
    contact_email   VARCHAR(60) NULL,
    contact_phone   VARCHAR(13) NULL,
    CONSTRAINT chk_app_email CHECK (contact_email IS NULL OR contact_email REGEXP '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$'),
    CONSTRAINT chk_app_phone CHECK (contact_phone IS NULL OR contact_phone REGEXP '^\\+92[0-9]{10}$'),
    CONSTRAINT chk_app_contact CHECK (contact_email IS NOT NULL OR contact_phone IS NOT NULL),
    CONSTRAINT fk_app_user  FOREIGN KEY (applicant_id) REFERENCES users(user_id),
    CONSTRAINT fk_app_group FOREIGN KEY (group_id) REFERENCES `groups`(group_id)
) ENGINE=InnoDB;

-- Screen: Establish Event Framework
CREATE TABLE events (
    event_id        INT AUTO_INCREMENT PRIMARY KEY,
    event_name      VARCHAR(50) NOT NULL,
    event_type      ENUM('Tree Plantation','Cleanup Drive','Recycling Drive','Awareness Walk','Park Restoration') NOT NULL,
    venue           VARCHAR(60) NOT NULL,
    event_date      DATE NOT NULL,
    event_fee       DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    description     VARCHAR(300) NOT NULL,
    event_status    ENUM('Framework','Scheduled','Held','Validated','Cancelled') NOT NULL DEFAULT 'Framework',
    cancel_reason   VARCHAR(200) NOT NULL DEFAULT '',
    registration_open BOOLEAN NOT NULL DEFAULT TRUE,
    group_id        INT NOT NULL,
    leader_id       INT NOT NULL,
    area_id         INT NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    KEY ix_event_lookup (group_id, event_name, event_type, event_date, venue),   -- duplicates are checked by the app (cancelled events are ignored)
    CONSTRAINT chk_event_name CHECK (CHAR_LENGTH(event_name) >= 3),
    CONSTRAINT chk_event_fee  CHECK (event_fee >= 0 AND event_fee <= 100000),
    CONSTRAINT chk_event_desc CHECK (CHAR_LENGTH(description) >= 10),
    CONSTRAINT fk_event_group  FOREIGN KEY (group_id) REFERENCES `groups`(group_id),
    CONSTRAINT fk_event_leader FOREIGN KEY (leader_id) REFERENCES users(user_id),
    CONSTRAINT fk_event_area   FOREIGN KEY (area_id) REFERENCES areas(area_id)
) ENGINE=InnoDB;

CREATE TABLE event_items (
    item_id          INT AUTO_INCREMENT PRIMARY KEY,
    event_id         INT NOT NULL,
    item_name        VARCHAR(30)  NOT NULL,
    item_description VARCHAR(100) NOT NULL DEFAULT '',
    UNIQUE KEY uq_item (event_id, item_name),
    CONSTRAINT fk_item_event FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Screens: Create a Schedule for event, View event schedule
CREATE TABLE schedules (
    schedule_id    INT AUTO_INCREMENT PRIMARY KEY,
    event_id       INT NOT NULL,
    schedule_date  DATE NOT NULL,
    schedule_time  TIME NOT NULL,
    activity       VARCHAR(60) NOT NULL,
    description    VARCHAR(200) NOT NULL DEFAULT '',
    deleted        BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE KEY uq_slot (event_id, schedule_date, schedule_time),
    CONSTRAINT chk_sched_activity CHECK (CHAR_LENGTH(activity) >= 3),
    CONSTRAINT fk_sched_event FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Screen: Registration for an event (card data is never stored)
CREATE TABLE registrations (
    registration_no   VARCHAR(10) PRIMARY KEY,
    event_id          INT NOT NULL,
    member_id         INT NOT NULL,
    registration_date DATE NOT NULL,
    status            ENUM('Confirmed','Cancelled') NOT NULL DEFAULT 'Confirmed',
    contact_email     VARCHAR(60) NULL,
    contact_phone     VARCHAR(13) NULL,
    confirmation_via  VARCHAR(100) NOT NULL DEFAULT '',
    UNIQUE KEY uq_reg (event_id, member_id),
    CONSTRAINT chk_reg_contact CHECK (contact_email IS NOT NULL OR contact_phone IS NOT NULL),
    CONSTRAINT chk_reg_phone CHECK (contact_phone IS NULL OR contact_phone REGEXP '^\\+92[0-9]{10}$'),
    CONSTRAINT fk_reg_event  FOREIGN KEY (event_id) REFERENCES events(event_id),
    CONSTRAINT fk_reg_member FOREIGN KEY (member_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE payments (
    payment_id      INT AUTO_INCREMENT PRIMARY KEY,
    registration_no VARCHAR(10) NOT NULL UNIQUE,
    payment_amount  DECIMAL(8,2) NOT NULL,
    payment_date    DATE NOT NULL,
    payment_method  ENUM('Card','Cash on arrival','None (free event)') NOT NULL,
    payment_status  ENUM('Paid','Pending','Failed','Refunded') NOT NULL,
    receipt_no      VARCHAR(20) NULL UNIQUE,
    CONSTRAINT chk_pay_amount CHECK (payment_amount >= 0),
    CONSTRAINT fk_pay_reg FOREIGN KEY (registration_no) REFERENCES registrations(registration_no) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Screen: Submit member report (and Review Team Member Report)
CREATE TABLE member_reports (
    mreport_id      INT AUTO_INCREMENT PRIMARY KEY,
    event_id        INT NOT NULL,
    author_id       INT NOT NULL,
    report_type     VARCHAR(40) NOT NULL,
    report_date     DATE NOT NULL,
    content         VARCHAR(1000) NOT NULL,
    attachment_name VARCHAR(255) NOT NULL,
    report_status   ENUM('Submitted','Reviewed','Returned') NOT NULL DEFAULT 'Submitted',
    feedback        VARCHAR(300) NOT NULL DEFAULT '',
    UNIQUE KEY uq_member_report (event_id, author_id),
    CONSTRAINT chk_mr_content CHECK (CHAR_LENGTH(content) >= 20),
    CONSTRAINT chk_mr_file CHECK (LOWER(attachment_name) REGEXP '\\.(pdf|docx|txt)$'),
    CONSTRAINT fk_mr_event  FOREIGN KEY (event_id)  REFERENCES events(event_id),
    CONSTRAINT fk_mr_author FOREIGN KEY (author_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE member_report_additions (
    addition_id  INT AUTO_INCREMENT PRIMARY KEY,
    mreport_id   INT NOT NULL,
    content      VARCHAR(1000) NOT NULL,
    file_name    VARCHAR(255) NOT NULL,
    added_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_add_report FOREIGN KEY (mreport_id) REFERENCES member_reports(mreport_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Screen: Validate and review events
CREATE TABLE event_reports (
    ereport_id    INT AUTO_INCREMENT PRIMARY KEY,
    event_id      INT NOT NULL UNIQUE,
    author_id     INT NOT NULL,
    report_date   DATE NOT NULL,
    content       VARCHAR(2000) NOT NULL DEFAULT '',
    report_status ENUM('Submitted','Returned','Validated') NOT NULL DEFAULT 'Submitted',
    admin_id      INT NULL,
    admin_notes   VARCHAR(300) NOT NULL DEFAULT '',
    CONSTRAINT chk_er_notes CHECK (report_status = 'Submitted' OR CHAR_LENGTH(admin_notes) >= 10),
    CONSTRAINT fk_er_event  FOREIGN KEY (event_id)  REFERENCES events(event_id),
    CONSTRAINT fk_er_author FOREIGN KEY (author_id) REFERENCES users(user_id),
    CONSTRAINT fk_er_admin  FOREIGN KEY (admin_id)  REFERENCES users(user_id)
) ENGINE=InnoDB;

-- Screens: View Event Media, Upload Media
CREATE TABLE media (
    media_id    INT AUTO_INCREMENT PRIMARY KEY,
    event_id    INT NOT NULL,
    uploader_id INT NULL,
    file_name   VARCHAR(255) NOT NULL,
    media_type  ENUM('Photo','Video') NOT NULL,
    size_kb     INT NOT NULL,
    upload_date DATE NOT NULL,
    file_path   VARCHAR(255) NOT NULL DEFAULT '',
    CONSTRAINT chk_media_size CHECK (size_kb > 0),
    CONSTRAINT fk_media_event FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE,
    CONSTRAINT fk_media_user  FOREIGN KEY (uploader_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

-- Screen: View leader board (certificates are issued when an event is validated)
CREATE TABLE certificates (
    certificate_id   INT AUTO_INCREMENT PRIMARY KEY,
    certificate_type VARCHAR(40) NOT NULL,
    issue_date       DATE NOT NULL,
    holder_id        INT NOT NULL,
    event_id         INT NOT NULL,
    UNIQUE KEY uq_cert (holder_id, event_id),
    CONSTRAINT fk_cert_user  FOREIGN KEY (holder_id) REFERENCES users(user_id),
    CONSTRAINT fk_cert_event FOREIGN KEY (event_id)  REFERENCES events(event_id)
) ENGINE=InnoDB;

-- Leader board is computed from validated events, so it is a view, not stored data
CREATE VIEW leaderboard AS
SELECT g.group_id, g.group_name, a.area_name,
       (SELECT COUNT(*) FROM events e WHERE e.group_id = g.group_id AND e.event_status = 'Validated') AS validated_events,
       (SELECT COUNT(*) FROM events e WHERE e.group_id = g.group_id AND e.event_status = 'Validated') * 50
       + (SELECT COUNT(*) FROM users u WHERE u.group_id = g.group_id) * 5 AS score
FROM `groups` g JOIN areas a ON a.area_id = g.area_id
WHERE g.group_status = 'Active'
ORDER BY score DESC;

-- Alerts shown on the dashboard inbox (observer notifications, confirmations, decisions)
CREATE TABLE notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT NOT NULL,
    message         VARCHAR(1000) NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_note_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
-- SEED DATA (the demo data that used to be built inside the Java program)
-- Passwords are salted SHA-256 hashes: sha256(salt + password), as in Security.java
-- Demo logins: see README.txt
-- =====================================================================
INSERT INTO areas (area_id, area_name, area_location) VALUES
 (1012,'Sector F-10','Sector F-10, Islamabad'),
 (1013,'Sector F-11','Sector F-11, Islamabad'),
 (1014,'Sector G-11','Sector G-11, Islamabad'),
 (1015,'Sector E-7','Sector E-7, Islamabad');

INSERT INTO users (user_id, name, email, phone_no, password_hash, salt, role, team_name, area_id, group_id) VALUES
 (210045, 'Ali Khan', 'ali.khan@example.com', '+923001234567', 'a4ecde45279f37ac5793e343ec984426a252a8410b3c346132b47d49ac014091', '11524776277afbdaa74573b12329a733', 'Group Leader', 'Leadership', 1012, NULL),
 (210046, 'Sara Ahmed', 'sara.ahmed@example.com', '+923011234567', 'b58d716f9eea4a03b9bfeff41909c3bd04bfe14e9816faa78d52365dbce2400d', 'ffe2e980bcf915f6b663841779998c40', 'Group Member', NULL, 1012, NULL),
 (210088, 'Zainab Tariq', 'zainab.tariq@example.com', '+923021234567', 'cc50c3be0a19129a645bc6aaba65192e30ce9785bd3ad417120dd6d35683d0c8', 'b18800387976bdca04aee2a98666bce6', 'Team Member', 'Plantation & Logistics Team', 1012, NULL),
 (210089, 'Farhan Javed', 'farhan.javed@example.com', '+923091234567', 'e0569582f13471d2501f9b15f90c2e19a62634f3bc7a4342c9c9b6df31aacc76', '1814fcc43a2d1a09816be46320004fc6', 'Team Member', 'Media & Documentation Team', 1012, NULL),
 (100001, 'Hassan Raza', 'hassan.raza@example.com', '+923031234567', 'd7b5c30b922535d1f8b1331cafc59b170436b91a2d2949964d15cded6bd36328', 'ce600471e21b4c98f0db9a6f909d0933', 'Site Admin', NULL, NULL, NULL),
 (210051, 'Imran Shah', 'imran.shah@example.com', '+923051234567', '8382d413eb76561ab45500a4f55e6191ff610b905e28e5057b73b2ddc2161fad', '85324a47477cd8209650c5a63c067c3f', 'Group Leader', 'Leadership', 1012, NULL),
 (210052, 'Nadia Aslam', 'nadia.aslam@example.com', '+923061234567', '99fb4b4e8aa8059007064f7ce04b27271fcdcd7ac47ec797cc43418fba4defdf', '2d4948d8e1fc748e54b852ecbed33656', 'Group Leader', 'Leadership', 1013, NULL),
 (210050, 'Bilal Raza', 'bilal.raza@example.com', '+923041234567', 'a6bf920ed51e24441a78590b95b0d2b55350721856b9435e2657f85af698fb37', '940b82bbe2f2e0f5cd560cc5bf199fb9', 'Group Leader', 'Leadership', 1014, NULL),
 (210060, 'Omar Farooq', 'omar.farooq@example.com', '+923071234567', '4b4ecda12e31f589a747701497cae24bf1f47d9b595b6a8d83476a4165e4e273', '3583b1c97621421be04a82a760f5e6e3', 'User', NULL, 1012, NULL),
 (210061, 'Hira Malik', 'hira.malik@example.com', '+923081234567', 'a16f1ab66a5ada6acf71f3260f5ea4ef35ec1ed7cc7eef11890ec4be3d293dab', '59ca5613cffaf6444a49efdc961810a5', 'Group Leader', 'Leadership', 1015, NULL),
 (210070, 'Sana Iqbal', 'sana.iqbal@example.com', '+923121234567', 'b58f2cdcb3a86122102967166d2ef5571a8b5d95702ae60ef864f3c40e26d9a4', 'a2f0502dad453fbf0b84f410b5ca610c', 'Group Leader', 'Leadership', 1013, NULL),
 (210071, 'Tariq Mehmood', 'tariq.mehmood@example.com', '+923131234567', '98f1d63a7b0f15d500544b4f2ae9cc4f0e54a3416858b94f8d2d08496dc4160b', '33617120c9affc6bc79b5e31c571597f', 'Group Leader', 'Leadership', 1014, NULL),
 (210072, 'Rabia Noor', 'rabia.noor@example.com', '+923141234567', 'f9204aa29191b869e51b259c650b11daf53c33de80ad8cbdb02deacbbd08e024', 'b9e35a880a4ecdc181d0f547ab14c237', 'Group Leader', 'Leadership', 1015, NULL);

INSERT INTO `groups` (group_id, group_name, description, group_status, group_rank, area_id, leader_id, created_date, locked_date, lock_reason, retired_date, retire_reason, members_at_retirement) VALUES
 (30211, 'Green Margalla', 'Neighborhood volunteers cleaning and greening the Margalla trails.', 'Active', 0, 1012, 210045, DATE_ADD(CURDATE(), INTERVAL -200 DAY), NULL, '', NULL, '', 0),
 (30215, 'F-10 Eco Warriors', 'Weekend clean-up and recycling crew of Sector F-10.', 'Active', 0, 1012, 210051, DATE_ADD(CURDATE(), INTERVAL -180 DAY), NULL, '', NULL, '', 0),
 (30302, 'Margalla Trail Guardians', 'Protecting the trails and wildlife around Sector F-11.', 'Active', 0, 1013, 210052, DATE_ADD(CURDATE(), INTERVAL -150 DAY), NULL, '', NULL, '', 0),
 (30212, 'Clean Rawal', 'Keeping the Rawal Lake area clean and planted.', 'Active', 0, 1014, 210050, DATE_ADD(CURDATE(), INTERVAL -160 DAY), NULL, '', NULL, '', 0),
 (30303, 'Margalla Cleaners', 'Weekly cleaning crew of Sector F-11 (locked for inactivity).', 'Locked', 0, 1013, 210070, DATE_ADD(CURDATE(), INTERVAL -300 DAY), DATE_ADD(CURDATE(), INTERVAL -5 DAY), 'No activity for more than 90 days.', NULL, '', 0),
 (30304, 'Old Rawal Volunteers', 'Former volunteer crew of Sector G-11.', 'Retired', 0, 1014, 210071, DATE_ADD(CURDATE(), INTERVAL -400 DAY), NULL, '', DATE_ADD(CURDATE(), INTERVAL -30 DAY), 'The crew moved to another neighborhood.', 6);

UPDATE users SET group_id = 30211 WHERE user_id IN (210045, 210046, 210088, 210089);
UPDATE users SET group_id = 30215 WHERE user_id = 210051;
UPDATE users SET group_id = 30302 WHERE user_id = 210052;
UPDATE users SET group_id = 30212 WHERE user_id = 210050;
UPDATE users SET group_id = 30303 WHERE user_id = 210070;
-- 210071 leads the retired group: the leader keeps the role but has no active group; 210072 has no group yet.

INSERT INTO events (event_id, event_name, event_type, venue, event_date, event_fee, description, event_status, registration_open, group_id, leader_id, area_id, cancel_reason) VALUES
 (500101, 'Spring Plantation Drive', 'Tree Plantation', 'Margalla Trail 3 entrance', DATE_ADD(CURDATE(), INTERVAL 20 DAY), 500, 'Spring Plantation Drive organised by Green Margalla.', 'Scheduled', 1, 30211, 210045, 1012, ''),
 (500102, 'Margalla Trail Cleanup', 'Cleanup Drive', 'Margalla Trail 3', DATE_ADD(CURDATE(), INTERVAL -10 DAY), 0, 'Margalla Trail Cleanup organised by Green Margalla.', 'Held', 0, 30211, 210045, 1012, ''),
 (500103, 'Park Sapling Care', 'Tree Plantation', 'F-10 Markaz Park', DATE_ADD(CURDATE(), INTERVAL 30 DAY), 200, 'Park Sapling Care organised by Green Margalla.', 'Scheduled', 0, 30211, 210045, 1012, ''),
 (500104, 'Neighborhood Recycling Drive', 'Recycling Drive', 'F-10 Community Centre', DATE_ADD(CURDATE(), INTERVAL 40 DAY), 0, 'Neighborhood Recycling Drive organised by Green Margalla.', 'Framework', 1, 30211, 210045, 1012, ''),
 (500105, 'Rawal Lake Cleanup', 'Cleanup Drive', 'Rawal Lake viewpoint', DATE_ADD(CURDATE(), INTERVAL -25 DAY), 0, 'Rawal Lake Cleanup organised by Green Margalla.', 'Held', 0, 30211, 210045, 1012, ''),
 (500106, 'Winter Cleanup', 'Cleanup Drive', 'F-10 Markaz Park', DATE_ADD(CURDATE(), INTERVAL -50 DAY), 0, 'Winter Cleanup organised by Green Margalla.', 'Validated', 0, 30211, 210045, 1012, ''),
 (500107, 'Eco Park Cleanup', 'Cleanup Drive', 'F-10 Eco Park', DATE_ADD(CURDATE(), INTERVAL -35 DAY), 0, 'Eco Park Cleanup organised by F-10 Eco Warriors.', 'Validated', 0, 30215, 210051, 1012, ''),
 (500108, 'Sector Tree Drive', 'Tree Plantation', 'F-10 Markaz', DATE_ADD(CURDATE(), INTERVAL -60 DAY), 0, 'Sector Tree Drive organised by F-10 Eco Warriors.', 'Validated', 0, 30215, 210051, 1012, ''),
 (500109, 'Trail Guardians Cleanup', 'Cleanup Drive', 'F-11 Trail Head', DATE_ADD(CURDATE(), INTERVAL -20 DAY), 0, 'Trail Guardians Cleanup organised by Margalla Trail Guardians.', 'Validated', 0, 30302, 210052, 1013, ''),
 (500110, 'Rawal Tree Drive', 'Tree Plantation', 'G-11 Park', DATE_ADD(CURDATE(), INTERVAL -40 DAY), 0, 'Rawal Tree Drive organised by Clean Rawal.', 'Validated', 0, 30212, 210050, 1014, ''),
 (500111, 'Rawal Clean Up', 'Cleanup Drive', 'G-11 Park', DATE_ADD(CURDATE(), INTERVAL -70 DAY), 0, 'Rawal Clean Up organised by Clean Rawal.', 'Validated', 0, 30212, 210050, 1014, ''),
 (500112, 'Old Rawal Plantation', 'Tree Plantation', 'G-11 Nursery', DATE_ADD(CURDATE(), INTERVAL -90 DAY), 0, 'Old Rawal Plantation organised by Old Rawal Volunteers.', 'Validated', 0, 30304, 210071, 1014, ''),
 (500113, 'Old Rawal Cleanup', 'Cleanup Drive', 'G-11 Park', DATE_ADD(CURDATE(), INTERVAL -75 DAY), 0, 'Old Rawal Cleanup organised by Old Rawal Volunteers.', 'Validated', 0, 30304, 210071, 1014, ''),
 (500114, 'Old Rawal Farewell Walk', 'Awareness Walk', 'G-11 Markaz', DATE_ADD(CURDATE(), INTERVAL 10 DAY), 0, 'Old Rawal Farewell Walk planned by Old Rawal Volunteers.', 'Cancelled', 0, 30304, 210071, 1014, 'The group was retired.'),
 (500115, 'Cleaners Park Drive', 'Cleanup Drive', 'F-11 Park', DATE_ADD(CURDATE(), INTERVAL -120 DAY), 0, 'Cleaners Park Drive organised by Margalla Cleaners.', 'Validated', 0, 30303, 210070, 1013, ''),
 (500116, 'Monsoon Walk', 'Awareness Walk', 'F-10 Markaz', DATE_ADD(CURDATE(), INTERVAL 15 DAY), 0, 'Monsoon Walk organised by Green Margalla.', 'Cancelled', 0, 30211, 210045, 1012, 'Heavy rain was forecast.');

INSERT INTO event_items (event_id, item_name, item_description) VALUES
 (500112, 'Total trees', 'Total trees to be recorded'),
 (500113, 'Bags collected', 'Bags collected to be recorded'),
 (500115, 'Bags collected', 'Bags collected to be recorded'),
 (500101, 'Type of tree', 'Type of tree to be recorded'),
 (500101, 'Total trees', 'Total trees to be recorded'),
 (500102, 'Bags collected', 'Bags collected to be recorded'),
 (500103, 'Saplings watered', 'Saplings watered to be recorded'),
 (500104, 'Recyclables collected', 'Recyclables collected to be recorded'),
 (500105, 'Bags collected', 'Bags collected to be recorded'),
 (500105, 'Volunteers present', 'Volunteers present to be recorded'),
 (500106, 'Bags collected', 'Bags collected to be recorded'),
 (500107, 'Bags collected', 'Bags collected to be recorded'),
 (500108, 'Total trees', 'Total trees to be recorded'),
 (500109, 'Bags collected', 'Bags collected to be recorded'),
 (500110, 'Total trees', 'Total trees to be recorded'),
 (500111, 'Bags collected', 'Bags collected to be recorded');

INSERT INTO schedules (event_id, schedule_date, schedule_time, activity, description, deleted) VALUES
 (500101, DATE_ADD(CURDATE(), INTERVAL 20 DAY), '09:00:00', 'Registration and briefing', 'Meet at the main gate', 0),
 (500101, DATE_ADD(CURDATE(), INTERVAL 20 DAY), '10:30:00', 'Planting session', 'Plant saplings in assigned rows', 0),
 (500102, DATE_ADD(CURDATE(), INTERVAL -10 DAY), '08:00:00', 'Trail cleanup', 'Collect litter along the trail', 0),
 (500103, DATE_ADD(CURDATE(), INTERVAL 30 DAY), '16:00:00', 'Watering round', 'Water new saplings', 1),
 (500105, DATE_ADD(CURDATE(), INTERVAL -25 DAY), '07:30:00', 'Lakeside cleanup', 'Clean the viewpoint area', 0);

INSERT INTO event_reports (event_id, author_id, report_date, content, report_status, admin_id, admin_notes) VALUES
 (500112, 210071, DATE_ADD(CURDATE(), INTERVAL -89 DAY), 'Plantation finished; 60 saplings were planted.', 'Validated', 100001, 'Validated.'),
 (500113, 210071, DATE_ADD(CURDATE(), INTERVAL -74 DAY), 'Cleanup finished with 20 volunteers.', 'Validated', 100001, 'Validated.'),
 (500115, 210070, DATE_ADD(CURDATE(), INTERVAL -119 DAY), 'Park drive finished with 15 volunteers.', 'Validated', 100001, 'Validated.'),
 (500102, 210045, CURDATE(), 'Cleanup completed with 40 volunteers; 120 bags of waste collected along trail 3.', 'Submitted', NULL, ''),
 (500105, 210045, CURDATE(), 'Lake cleanup finished; 25 volunteers took part and the viewpoint area was cleared.', 'Submitted', NULL, ''),
 (500106, 210045, CURDATE(), 'Winter cleanup finished with 18 volunteers.', 'Validated', 100001, 'Validated earlier.');

INSERT INTO group_requests (requester_id, group_name, area_id, description, request_status, request_date, approval_date, created_group_id, request_type, target_group_id, decision_note) VALUES
 (210072, 'E-7 Green Team', 1015, 'Neighborhood volunteers for tree plantation and cleanup drives in Sector E-7.', 'Submitted', CURDATE(), NULL, NULL, 'Establishment', NULL, ''),
 (210070, 'Margalla Cleaners', 1013, 'Please unlock our group: we have planned new cleanup drives for next month.', 'Submitted', CURDATE(), NULL, NULL, 'Unlock', 30303, '');

INSERT INTO member_reports (event_id, author_id, report_type, report_date, content, attachment_name, report_status, feedback) VALUES
 (500102, 210088, 'Plantation & Logistics Team', DATE_ADD(CURDATE(), INTERVAL -8 DAY), 'Handled volunteer check-in and tools. 40 volunteers arrived; gloves and bags ran short at 9:30.', 'logistics_report.pdf', 'Submitted', ''),
 (500105, 210089, 'Media & Documentation Team', DATE_ADD(CURDATE(), INTERVAL -20 DAY), 'Photographed the cleanup from start to finish and uploaded 2 photos to the media directory.', 'media_report.docx', 'Submitted', '');

INSERT INTO media (event_id, uploader_id, file_name, media_type, size_kb, upload_date) VALUES
 (500102, 210088, 'trail_cleanup_01.jpg', 'Photo', 2400, DATE_ADD(CURDATE(), INTERVAL -9 DAY)),
 (500102, 210088, 'trail_cleanup_02.png', 'Photo', 3100, DATE_ADD(CURDATE(), INTERVAL -9 DAY)),
 (500102, 210089, 'trail_cleanup_walkthrough.mp4', 'Video', 48200, DATE_ADD(CURDATE(), INTERVAL -8 DAY)),
 (500105, 210089, 'lake_cleanup_01.jpg', 'Photo', 2800, DATE_ADD(CURDATE(), INTERVAL -24 DAY)),
 (500105, 210089, 'lake_cleanup_02.jpg', 'Photo', 2650, DATE_ADD(CURDATE(), INTERVAL -24 DAY)),
 (500106, 210088, 'winter_cleanup.jpg', 'Photo', 1900, DATE_ADD(CURDATE(), INTERVAL -49 DAY));

-- Group memberships: every member / leader belongs to the group in users.group_id; Sara also joined a second group of her area.
INSERT INTO group_members (user_id, group_id) SELECT user_id, group_id FROM users WHERE group_id IS NOT NULL;
INSERT INTO group_members (user_id, group_id) VALUES (210046, 30215);
