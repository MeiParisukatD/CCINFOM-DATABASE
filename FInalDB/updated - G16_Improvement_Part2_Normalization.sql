-- =====================================================================
-- GROUP 16: AMBULANCE SCHEDULING AND MONITORING
-- DATABASE IMPROVEMENT - PART 2 OF 2
-- =====================================================================
-- WHAT THIS PART DOES
--   * Splits requests into subtypes: scheduled_requests (appointment facts)
--     and emergency_requests (incident facts). A blank is now either a
--     missing row (not applicable) or a NOT NULL column (must be supplied).
--   * Reservations point at scheduled_requests, so the database itself
--     guarantees "scheduled-only reservations".
--   * Removes repeated descriptions: requests.brgyname, ambulances.basename,
--     personnel.basename (names now live only in barangays / bases).
--   * Adds views with the OLD column names so most SELECT code only needs
--     a table-name change, plus stored procedures to create a request and
--     its subtype row together.
-- =====================================================================

USE G16_ambulance;

-- ---------------------------------------------------------------------
-- 1. SUBTYPE TABLES
-- ---------------------------------------------------------------------
ALTER TABLE requests ADD CONSTRAINT uq_requests_no_kind UNIQUE (req_no, reqtype);

CREATE TABLE scheduled_requests (
    req_no  VARCHAR(24) NOT NULL,
    reqtype VARCHAR(20) GENERATED ALWAYS AS ('Scheduled') STORED NOT NULL,
    apptat  DATETIME    NOT NULL,
    apptref VARCHAR(60) NOT NULL,
    PRIMARY KEY (req_no),
    CONSTRAINT fk_sched_request FOREIGN KEY (req_no, reqtype)
        REFERENCES requests (req_no, reqtype) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_sched_ref CHECK (CHAR_LENGTH(TRIM(apptref)) > 0)
) ENGINE = InnoDB;

CREATE TABLE emergency_requests (
    req_no   VARCHAR(24) NOT NULL,
    reqtype  VARCHAR(20) GENERATED ALWAYS AS ('Emergency') STORED NOT NULL,
    incdtype VARCHAR(20) NOT NULL,
    callref  VARCHAR(60) NOT NULL,
    PRIMARY KEY (req_no),
    CONSTRAINT fk_emerg_request FOREIGN KEY (req_no, reqtype)
        REFERENCES requests (req_no, reqtype) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_emerg_incident FOREIGN KEY (incdtype)
        REFERENCES incident_types (incdtype) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_emerg_ref CHECK (CHAR_LENGTH(TRIM(callref)) > 0)
) ENGINE = InnoDB;

INSERT INTO scheduled_requests (req_no, apptat, apptref)
SELECT req_no, apptat, apptref FROM requests WHERE reqtype = 'Scheduled';

INSERT INTO emergency_requests (req_no, incdtype, callref)
SELECT req_no, incdtype, callref FROM requests WHERE reqtype = 'Emergency';

-- Sanity: both counts must equal the number of requests of that kind
SELECT (SELECT COUNT(*) FROM requests WHERE reqtype = 'Scheduled') AS scheduled_in_requests,
       (SELECT COUNT(*) FROM scheduled_requests)                  AS scheduled_in_subtype,
       (SELECT COUNT(*) FROM requests WHERE reqtype = 'Emergency') AS emergency_in_requests,
       (SELECT COUNT(*) FROM emergency_requests)                  AS emergency_in_subtype;

-- ---------------------------------------------------------------------
-- 2. RESERVATIONS -> SCHEDULED REQUESTS ONLY
-- ---------------------------------------------------------------------
ALTER TABLE reservations
    ADD CONSTRAINT fk_res_scheduled FOREIGN KEY (req_no)
        REFERENCES scheduled_requests (req_no) ON DELETE RESTRICT ON UPDATE RESTRICT;

ALTER TABLE reservations DROP FOREIGN KEY fk_request_reservation;

-- ---------------------------------------------------------------------
-- 3. RETIRE THE PART 1 REQUEST TRIGGERS / CHECK THAT THE SUBTYPES REPLACE
--    AND PROVIDE ATOMIC REQUEST + SUBTYPE CREATION PROCEDURES
-- ---------------------------------------------------------------------
DELIMITER $$

DROP TRIGGER IF EXISTS trg_requests_bi$$
DROP TRIGGER IF EXISTS trg_requests_bu$$
DROP PROCEDURE IF EXISTS sp_check_request_kind$$

CREATE TRIGGER trg_requests_bu BEFORE UPDATE ON requests FOR EACH ROW
BEGIN
    IF NEW.reqtype <> OLD.reqtype OR NEW.received <> OLD.received THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Request kind and received time cannot be changed.';
    END IF;
END$$

-- Reservation check no longer needs the "Scheduled only" part (the FK does it)
DROP PROCEDURE IF EXISTS sp_check_reservation$$
CREATE PROCEDURE sp_check_reservation(IN p_req_no VARCHAR(24), IN p_bookedat DATETIME)
BEGIN
    DECLARE v_recv DATETIME;
    SELECT received INTO v_recv FROM requests WHERE req_no = p_req_no;
    IF v_recv IS NOT NULL AND p_bookedat < v_recv THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Booking time cannot precede the time the request was received.';
    END IF;
END$$

-- Appointment cannot precede receipt (was a CHECK on requests in Part 1)
CREATE TRIGGER trg_scheduled_bi BEFORE INSERT ON scheduled_requests FOR EACH ROW
BEGIN
    DECLARE v_recv DATETIME;
    SELECT received INTO v_recv FROM requests WHERE req_no = NEW.req_no;
    IF v_recv IS NOT NULL AND NEW.apptat < v_recv THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Appointment cannot be before the request was received.';
    END IF;
END$$

CREATE TRIGGER trg_scheduled_bu BEFORE UPDATE ON scheduled_requests FOR EACH ROW
BEGIN
    DECLARE v_recv DATETIME;
    SELECT received INTO v_recv FROM requests WHERE req_no = NEW.req_no;
    IF v_recv IS NOT NULL AND NEW.apptat < v_recv THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Appointment cannot be before the request was received.';
    END IF;
END$$

-- Create a Scheduled request and its appointment row together (all or nothing)
DROP PROCEDURE IF EXISTS sp_create_scheduled_request$$
CREATE PROCEDURE sp_create_scheduled_request(
    IN p_req_no   VARCHAR(24),  IN p_received DATETIME,
    IN p_caller   VARCHAR(120), IN p_phone    VARCHAR(30),
    IN p_patref   VARCHAR(24),  IN p_pickup   VARCHAR(200),
    IN p_dest     VARCHAR(200), IN p_brgycode VARCHAR(12),
    IN p_reqstat  VARCHAR(20),  IN p_remarks  VARCHAR(500),
    IN p_apptat   DATETIME,     IN p_apptref  VARCHAR(60))
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    START TRANSACTION;
    INSERT INTO requests (req_no, reqtype, received, caller, phone, patref,
                          pickup, dest, brgycode, reqstat, remarks)
    VALUES (p_req_no, 'Scheduled', p_received, p_caller, p_phone, p_patref,
            p_pickup, p_dest, p_brgycode, COALESCE(p_reqstat, 'Pending'), p_remarks);
    INSERT INTO scheduled_requests (req_no, apptat, apptref)
    VALUES (p_req_no, p_apptat, p_apptref);
    COMMIT;
END$$

-- Create an Emergency request and its incident row together (all or nothing)
DROP PROCEDURE IF EXISTS sp_create_emergency_request$$
CREATE PROCEDURE sp_create_emergency_request(
    IN p_req_no   VARCHAR(24),  IN p_received DATETIME,
    IN p_caller   VARCHAR(120), IN p_phone    VARCHAR(30),
    IN p_patref   VARCHAR(24),  IN p_pickup   VARCHAR(200),
    IN p_dest     VARCHAR(200), IN p_brgycode VARCHAR(12),
    IN p_reqstat  VARCHAR(20),  IN p_remarks  VARCHAR(500),
    IN p_incdtype VARCHAR(20),  IN p_callref  VARCHAR(60))
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    START TRANSACTION;
    INSERT INTO requests (req_no, reqtype, received, caller, phone, patref,
                          pickup, dest, brgycode, reqstat, remarks)
    VALUES (p_req_no, 'Emergency', p_received, p_caller, p_phone, p_patref,
            p_pickup, p_dest, p_brgycode, COALESCE(p_reqstat, 'Pending'), p_remarks);
    INSERT INTO emergency_requests (req_no, incdtype, callref)
    VALUES (p_req_no, p_incdtype, p_callref);
    COMMIT;
END$$

DELIMITER ;

-- ---------------------------------------------------------------------
-- 4. DROP THE REPEATED / MOVED COLUMNS
-- ---------------------------------------------------------------------
ALTER TABLE requests
    DROP CHECK chk_req_appt_after_received,
    DROP FOREIGN KEY fk_requests_incident,
    DROP FOREIGN KEY fk_requests_barangay;

ALTER TABLE requests
    DROP COLUMN apptat,
    DROP COLUMN apptref,
    DROP COLUMN incdtype,
    DROP COLUMN callref,
    DROP COLUMN brgyname;

ALTER TABLE requests
    ADD CONSTRAINT fk_requests_barangay_code FOREIGN KEY (brgycode)
        REFERENCES barangays (brgycode) ON DELETE RESTRICT ON UPDATE RESTRICT;

ALTER TABLE ambulances DROP FOREIGN KEY fk_ambulances_base;
ALTER TABLE ambulances DROP COLUMN basename;
ALTER TABLE ambulances
    ADD CONSTRAINT fk_ambulances_base_code FOREIGN KEY (basecode)
        REFERENCES bases (basecode) ON DELETE RESTRICT ON UPDATE RESTRICT;

ALTER TABLE personnel DROP FOREIGN KEY fk_personnel_base;
ALTER TABLE personnel DROP COLUMN basename;
ALTER TABLE personnel
    ADD CONSTRAINT fk_personnel_base_code FOREIGN KEY (basecode)
        REFERENCES bases (basecode) ON DELETE RESTRICT ON UPDATE RESTRICT;

-- ---------------------------------------------------------------------
-- 5. COMPATIBILITY VIEWS (same column names the DAOs already read)
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW v_requests AS
SELECT q.req_no, q.reqtype, q.received, q.caller, q.phone, q.patref, q.pickup,
       q.dest, q.brgycode, b.brgyname, q.reqstat,
       s.apptat, s.apptref, e.incdtype, e.callref, q.remarks
FROM requests q
JOIN barangays b            ON b.brgycode = q.brgycode
LEFT JOIN scheduled_requests s ON s.req_no = q.req_no
LEFT JOIN emergency_requests e ON e.req_no = q.req_no;

CREATE OR REPLACE VIEW v_ambulances AS
SELECT a.amb_no, a.plate_no, a.unitname, a.basecode, b.basename,
       a.capacity, a.vehstat, a.regdate
FROM ambulances a
JOIN bases b ON b.basecode = a.basecode;

CREATE OR REPLACE VIEW v_personnel AS
SELECT p.per_no, p.lastname, p.frstname, p.jobrole, p.candrive, p.canattnd,
       p.basecode, b.basename, p.staffst, p.regdate
FROM personnel p
JOIN bases b ON b.basecode = p.basecode;

-- ---------------------------------------------------------------------
-- 6. VERIFY
-- ---------------------------------------------------------------------
SELECT COUNT(*) AS requests_via_view FROM v_requests;        -- 843 on the seed data
SELECT COUNT(*) AS ambulances_via_view FROM v_ambulances;    -- 10
SELECT COUNT(*) AS personnel_via_view FROM v_personnel;      -- 38