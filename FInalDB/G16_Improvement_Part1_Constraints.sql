-- =====================================================================
-- GROUP 16: AMBULANCE SCHEDULING AND MONITORING
-- DATABASE IMPROVEMENT - PART 1 OF 2 
-- =====================================================================
--   * Reference tables for bases, barangays, request kinds, incident types,
--     job roles and crew roles (shared, maintained descriptions).
--   * Composite foreign keys so a base/barangay code can never carry a
--     different name than the reference table says.
--   * CHECK constraints for capacity, intervals, milestone order and the
--     deployment state/milestone rules.
--   * One current Reserved booking and one active deployment per request.
--   * A deployment must agree with its reservation (request + vehicle).
--   * Triggers for rules that span tables (scheduled-only reservations,
--     booking chronology, crew eligibility, before-departure staffing).
--   * Indexes for the search screens and reports.
-- =====================================================================

USE G16_ambulance;

-- ---------------------------------------------------------------------
-- 0. PRE-FLIGHT (every query below must return ZERO rows)
-- ---------------------------------------------------------------------
SELECT VERSION() AS mysql_version;   -- must be 8.0.16 or higher

SELECT basecode, COUNT(DISTINCT basename) AS names
FROM (SELECT basecode, basename FROM ambulances
      UNION ALL
      SELECT basecode, basename FROM personnel) x
GROUP BY basecode HAVING names > 1;

SELECT brgycode, COUNT(DISTINCT brgyname) AS names
FROM requests GROUP BY brgycode HAVING names > 1;

-- ---------------------------------------------------------------------
-- 1. REFERENCE TABLES
-- ---------------------------------------------------------------------
CREATE TABLE bases (
    basecode VARCHAR(12)  NOT NULL,
    basename VARCHAR(100) NOT NULL,
    PRIMARY KEY (basecode),
    CONSTRAINT uq_bases_name      UNIQUE (basename),
    CONSTRAINT uq_bases_code_name UNIQUE (basecode, basename),
    CONSTRAINT chk_bases_name     CHECK (CHAR_LENGTH(TRIM(basename)) > 0)
) ENGINE = InnoDB;

INSERT INTO bases (basecode, basename)
SELECT basecode, MIN(basename)
FROM (SELECT basecode, basename FROM ambulances
      UNION ALL
      SELECT basecode, basename FROM personnel) x
GROUP BY basecode;

CREATE TABLE barangays (
    brgycode VARCHAR(12)  NOT NULL,
    brgyname VARCHAR(100) NOT NULL,
    PRIMARY KEY (brgycode),
    CONSTRAINT uq_barangays_name      UNIQUE (brgyname),
    CONSTRAINT uq_barangays_code_name UNIQUE (brgycode, brgyname),
    CONSTRAINT chk_barangays_name     CHECK (CHAR_LENGTH(TRIM(brgyname)) > 0)
) ENGINE = InnoDB;

INSERT INTO barangays (brgycode, brgyname)
SELECT brgycode, MIN(brgyname) FROM requests GROUP BY brgycode;

CREATE TABLE request_kinds (
    reqtype     VARCHAR(20)  NOT NULL,
    description VARCHAR(300) NOT NULL,
    PRIMARY KEY (reqtype)
) ENGINE = InnoDB;

INSERT INTO request_kinds (reqtype, description) VALUES
('Scheduled', 'Planned transport tied to an appointment. Requires appointment time and reference; may receive a vehicle reservation.'),
('Emergency', 'Unplanned transport from a reported incident. Requires incident category and call reference; never receives a reservation.');

CREATE TABLE incident_types (
    incdtype    VARCHAR(20)  NOT NULL,
    description VARCHAR(300) NOT NULL,
    PRIMARY KEY (incdtype)
) ENGINE = InnoDB;

INSERT INTO incident_types (incdtype, description) VALUES
('RoadIncident',     'Reported road or traffic incident. A report category, not a clinical assessment.'),
('MedicalTransport', 'Reported need for medical transport. A report category, not a diagnosis or triage level.'),
('InjuryReport',     'Reported injury. A report category, not a clinical assessment.'),
('Assistance',       'Reported request for general assistance.'),
('Other',            'Any reported request that fits no other category.');

CREATE TABLE job_roles (
    jobrole     VARCHAR(20)  NOT NULL,
    description VARCHAR(300) NOT NULL,
    PRIMARY KEY (jobrole)
) ENGINE = InnoDB;

INSERT INTO job_roles (jobrole, description) VALUES
('Driver',             'Registered organizational function: vehicle driver. Assignment eligibility is decided by candrive, not by this title.'),
('TransportAttendant', 'Registered organizational function: transport attendant. Assignment eligibility is decided by canattnd, not by this title.'),
('Coordinator',        'Registered organizational function: coordination office. May be permitted for an assignment role through the eligibility flags.'),
('SupportStaff',       'Registered organizational function: support. May be permitted for an assignment role through the eligibility flags.');

CREATE TABLE crew_roles (
    role        VARCHAR(12)  NOT NULL,
    description VARCHAR(300) NOT NULL,
    PRIMARY KEY (role)
) ENGINE = InnoDB;

INSERT INTO crew_roles (role, description) VALUES
('Driver',    'Role actually performed on one deployment: drives the vehicle. Exactly one per deployment; needs candrive = Yes.'),
('Attendant', 'Role actually performed on one deployment: attends the transport. At least one per deployment; needs canattnd = Yes.');

-- ---------------------------------------------------------------------
-- 2. TURN ENUM CODES INTO REFERENCES + PROTECT SHARED DESCRIPTIONS
--    (JDBC code keeps reading/writing the same strings.)
-- ---------------------------------------------------------------------
ALTER TABLE requests
    MODIFY reqtype  VARCHAR(20) NOT NULL,
    MODIFY incdtype VARCHAR(20) NULL;
ALTER TABLE personnel MODIFY jobrole VARCHAR(20) NOT NULL;
ALTER TABLE crew      MODIFY role    VARCHAR(12) NOT NULL;

ALTER TABLE requests
    ADD CONSTRAINT fk_requests_kind FOREIGN KEY (reqtype)
        REFERENCES request_kinds (reqtype) ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_requests_incident FOREIGN KEY (incdtype)
        REFERENCES incident_types (incdtype) ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_requests_barangay FOREIGN KEY (brgycode, brgyname)
        REFERENCES barangays (brgycode, brgyname) ON DELETE RESTRICT ON UPDATE RESTRICT;

ALTER TABLE ambulances
    ADD CONSTRAINT fk_ambulances_base FOREIGN KEY (basecode, basename)
        REFERENCES bases (basecode, basename) ON DELETE RESTRICT ON UPDATE RESTRICT;

ALTER TABLE personnel
    ADD CONSTRAINT fk_personnel_base FOREIGN KEY (basecode, basename)
        REFERENCES bases (basecode, basename) ON DELETE RESTRICT ON UPDATE RESTRICT,
    ADD CONSTRAINT fk_personnel_job FOREIGN KEY (jobrole)
        REFERENCES job_roles (jobrole) ON DELETE RESTRICT ON UPDATE RESTRICT;

ALTER TABLE crew
    ADD CONSTRAINT fk_crew_role FOREIGN KEY (role)
        REFERENCES crew_roles (role) ON DELETE RESTRICT ON UPDATE RESTRICT;

-- ---------------------------------------------------------------------
-- 3. CHECK CONSTRAINTS (kept off foreign-key columns on purpose)
-- ---------------------------------------------------------------------
ALTER TABLE ambulances
    ADD CONSTRAINT chk_amb_capacity CHECK (capacity > 0),
    ADD CONSTRAINT chk_amb_unitname CHECK (CHAR_LENGTH(TRIM(unitname)) > 0);

ALTER TABLE personnel
    ADD CONSTRAINT chk_per_names CHECK (CHAR_LENGTH(TRIM(lastname)) > 0
                                    AND CHAR_LENGTH(TRIM(frstname)) > 0);

ALTER TABLE requests
    ADD CONSTRAINT chk_req_text CHECK (CHAR_LENGTH(TRIM(caller)) > 0
                                   AND CHAR_LENGTH(TRIM(patref)) > 0
                                   AND CHAR_LENGTH(TRIM(pickup)) > 0),
    ADD CONSTRAINT chk_req_appt_after_received CHECK (apptat IS NULL OR apptat >= received);

ALTER TABLE reservations
    ADD CONSTRAINT chk_res_interval CHECK (planto > planfrom);

ALTER TABLE deployments
    ADD CONSTRAINT chk_dep_plan CHECK (planend > assigned),
    ADD CONSTRAINT chk_dep_milestones CHECK (
        (departat IS NULL OR departat >= assigned)
    AND (arriveat IS NULL OR (departat IS NOT NULL AND arriveat >= departat))
    AND (destat   IS NULL OR (arriveat IS NOT NULL AND destat   >= arriveat))
    AND (clearat  IS NULL OR clearat >= COALESCE(destat, arriveat, departat, assigned))),
    ADD CONSTRAINT chk_dep_state CHECK (
        (depstat = 'Assigned'  AND departat IS NULL     AND arriveat IS NULL     AND destat IS NULL     AND clearat IS NULL)
     OR (depstat = 'EnRoute'   AND departat IS NOT NULL AND arriveat IS NULL     AND destat IS NULL     AND clearat IS NULL)
     OR (depstat = 'AtPickup'  AND departat IS NOT NULL AND arriveat IS NOT NULL AND destat IS NULL     AND clearat IS NULL)
     OR (depstat = 'Completed' AND departat IS NOT NULL AND arriveat IS NOT NULL AND destat IS NOT NULL AND clearat IS NOT NULL)
     OR (depstat = 'Aborted'   AND clearat IS NOT NULL
                               AND endnote IS NOT NULL AND CHAR_LENGTH(TRIM(endnote)) > 0));

-- ---------------------------------------------------------------------
-- 4. ONE CURRENT RESERVED BOOKING / ONE ACTIVE DEPLOYMENT PER REQUEST
--    (MySQL has no partial unique index, so a generated column is NULL
--     except while the row is "current"; UNIQUE ignores NULLs.)
-- ---------------------------------------------------------------------
ALTER TABLE reservations
    ADD COLUMN current_req_no VARCHAR(24)
        GENERATED ALWAYS AS (CASE WHEN resstat = 'Reserved' THEN req_no ELSE NULL END) STORED,
    ADD CONSTRAINT uq_one_reserved_per_request UNIQUE (current_req_no);

ALTER TABLE deployments
    ADD COLUMN active_req_no VARCHAR(24)
        GENERATED ALWAYS AS (CASE WHEN depstat IN ('Assigned','EnRoute','AtPickup')
                                  THEN req_no ELSE NULL END) STORED,
    ADD CONSTRAINT uq_one_active_per_request UNIQUE (active_req_no);

-- ---------------------------------------------------------------------
-- 5. A DEPLOYMENT MUST AGREE WITH ITS RESERVATION (request + vehicle)
--    res_no stays NULL for emergencies; a NULL part skips this check.
-- ---------------------------------------------------------------------
ALTER TABLE reservations
    ADD CONSTRAINT uq_res_req_amb UNIQUE (res_no, req_no, amb_no);

ALTER TABLE deployments
    ADD CONSTRAINT fk_dep_res_agree FOREIGN KEY (res_no, req_no, amb_no)
        REFERENCES reservations (res_no, req_no, amb_no)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

ALTER TABLE deployments DROP FOREIGN KEY fk_reservation_deployment;

-- ---------------------------------------------------------------------
-- 6. CROSS-TABLE RULES (procedures + triggers)
-- ---------------------------------------------------------------------
DELIMITER $$

-- 6.1 Request: kind-specific fields, fixed identity and chronology
DROP PROCEDURE IF EXISTS sp_check_request_kind$$
CREATE PROCEDURE sp_check_request_kind(
    IN p_type VARCHAR(20), IN p_apptat DATETIME, IN p_apptref VARCHAR(60),
    IN p_incd VARCHAR(20), IN p_callref VARCHAR(60))
BEGIN
    IF p_type = 'Scheduled' THEN
        IF p_apptat IS NULL OR p_apptref IS NULL OR CHAR_LENGTH(TRIM(p_apptref)) = 0
           OR p_incd IS NOT NULL OR p_callref IS NOT NULL THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
              'Scheduled request needs appointment time and reference, and no incident fields.';
        END IF;
    ELSEIF p_type = 'Emergency' THEN
        IF p_incd IS NULL OR p_callref IS NULL OR CHAR_LENGTH(TRIM(p_callref)) = 0
           OR p_apptat IS NOT NULL OR p_apptref IS NOT NULL THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
              'Emergency request needs incident category and call reference, and no appointment fields.';
        END IF;
    END IF;
END$$

DROP TRIGGER IF EXISTS trg_requests_bi$$
CREATE TRIGGER trg_requests_bi BEFORE INSERT ON requests FOR EACH ROW
BEGIN
    CALL sp_check_request_kind(NEW.reqtype, NEW.apptat, NEW.apptref, NEW.incdtype, NEW.callref);
END$$

DROP TRIGGER IF EXISTS trg_requests_bu$$
CREATE TRIGGER trg_requests_bu BEFORE UPDATE ON requests FOR EACH ROW
BEGIN
    IF NEW.reqtype <> OLD.reqtype OR NEW.received <> OLD.received THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Request kind and received time cannot be changed.';
    END IF;
    CALL sp_check_request_kind(NEW.reqtype, NEW.apptat, NEW.apptref, NEW.incdtype, NEW.callref);
END$$

-- 6.2 Reservation: scheduled-only, booked after receipt, history preserved
DROP PROCEDURE IF EXISTS sp_check_reservation$$
CREATE PROCEDURE sp_check_reservation(IN p_req_no VARCHAR(24), IN p_bookedat DATETIME)
BEGIN
    DECLARE v_type VARCHAR(20);
    DECLARE v_recv DATETIME;
    SELECT reqtype, received INTO v_type, v_recv FROM requests WHERE req_no = p_req_no;
    IF v_type IS NOT NULL AND v_type <> 'Scheduled' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Only Scheduled requests can have reservations.';
    END IF;
    IF v_recv IS NOT NULL AND p_bookedat < v_recv THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Booking time cannot precede the time the request was received.';
    END IF;
END$$

DROP TRIGGER IF EXISTS trg_reservations_bi$$
CREATE TRIGGER trg_reservations_bi BEFORE INSERT ON reservations FOR EACH ROW
BEGIN
    CALL sp_check_reservation(NEW.req_no, NEW.bookedat);
END$$

DROP TRIGGER IF EXISTS trg_reservations_bu$$
CREATE TRIGGER trg_reservations_bu BEFORE UPDATE ON reservations FOR EACH ROW
BEGIN
    IF NEW.req_no <> OLD.req_no OR NEW.amb_no <> OLD.amb_no THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Request and vehicle of a booking cannot change; supersede the booking instead.';
    END IF;
    IF OLD.resstat <> 'Reserved' AND NEW.resstat <> OLD.resstat THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Only a Reserved booking can change state.';
    END IF;
    IF NEW.bookedat <> OLD.bookedat THEN
        CALL sp_check_reservation(NEW.req_no, NEW.bookedat);
    END IF;
END$$

-- 6.3 Deployment: emergency has no reservation, fixed attribution,
--     final states stay final, staffing before departure
DROP TRIGGER IF EXISTS trg_deployments_bi$$
CREATE TRIGGER trg_deployments_bi BEFORE INSERT ON deployments FOR EACH ROW
BEGIN
    DECLARE v_type VARCHAR(20);
    IF NEW.res_no IS NOT NULL THEN
        SELECT reqtype INTO v_type FROM requests WHERE req_no = NEW.req_no;
        IF v_type = 'Emergency' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
              'Emergency deployments cannot be linked to a reservation.';
        END IF;
    END IF;
END$$

DROP TRIGGER IF EXISTS trg_deployments_bu$$
CREATE TRIGGER trg_deployments_bu BEFORE UPDATE ON deployments FOR EACH ROW
BEGIN
    DECLARE v_drivers INT DEFAULT 0;
    DECLARE v_attendants INT DEFAULT 0;

    IF NEW.req_no <> OLD.req_no OR NEW.amb_no <> OLD.amb_no
       OR NOT (NEW.res_no <=> OLD.res_no) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Request, reservation and vehicle of a deployment cannot be changed by an ordinary edit.';
    END IF;

    IF OLD.depstat IN ('Completed','Aborted') AND NEW.depstat <> OLD.depstat THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'A Completed or Aborted deployment cannot change state.';
    END IF;

    IF NEW.departat IS NOT NULL AND OLD.departat IS NULL THEN
        SELECT COALESCE(SUM(role = 'Driver'), 0), COALESCE(SUM(role = 'Attendant'), 0)
          INTO v_drivers, v_attendants
          FROM crew WHERE dep_no = NEW.dep_no;
        IF v_drivers <> 1 OR v_attendants < 1 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
              'Departure needs exactly one Driver and at least one Attendant on the crew.';
        END IF;
    END IF;
END$$

-- 6.4 Crew: eligible + Active staff, no changes after departure
DROP PROCEDURE IF EXISTS sp_check_crew_person$$
CREATE PROCEDURE sp_check_crew_person(IN p_per_no VARCHAR(16), IN p_role VARCHAR(12))
BEGIN
    DECLARE v_drive VARCHAR(3);
    DECLARE v_att   VARCHAR(3);
    DECLARE v_st    VARCHAR(20);
    SELECT candrive, canattnd, staffst INTO v_drive, v_att, v_st
      FROM personnel WHERE per_no = p_per_no;
    IF v_st IS NOT NULL THEN
        IF v_st <> 'Active' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
              'Only Active staff can be assigned to a deployment.';
        END IF;
        IF p_role = 'Driver' AND v_drive <> 'Yes' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
              'This person is not permitted to drive (candrive = No).';
        END IF;
        IF p_role = 'Attendant' AND v_att <> 'Yes' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
              'This person is not permitted to attend (canattnd = No).';
        END IF;
    END IF;
END$$

DROP PROCEDURE IF EXISTS sp_check_crew_editable$$
CREATE PROCEDURE sp_check_crew_editable(IN p_dep_no VARCHAR(24))
BEGIN
    DECLARE v_depart DATETIME;
    SELECT departat INTO v_depart FROM deployments WHERE dep_no = p_dep_no;
    IF v_depart IS NOT NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'Crew cannot be changed after the deployment has departed.';
    END IF;
END$$

DROP TRIGGER IF EXISTS trg_crew_bi$$
CREATE TRIGGER trg_crew_bi BEFORE INSERT ON crew FOR EACH ROW
BEGIN
    CALL sp_check_crew_editable(NEW.dep_no);
    CALL sp_check_crew_person(NEW.per_no, NEW.role);
END$$

DROP TRIGGER IF EXISTS trg_crew_bu$$
CREATE TRIGGER trg_crew_bu BEFORE UPDATE ON crew FOR EACH ROW
BEGIN
    IF NEW.dep_no <> OLD.dep_no THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT =
          'A crew row cannot be moved to another deployment.';
    END IF;
    IF NEW.per_no <> OLD.per_no OR NEW.role <> OLD.role THEN
        CALL sp_check_crew_editable(NEW.dep_no);
        CALL sp_check_crew_person(NEW.per_no, NEW.role);
    END IF;
END$$

DROP TRIGGER IF EXISTS trg_crew_bd$$
CREATE TRIGGER trg_crew_bd BEFORE DELETE ON crew FOR EACH ROW
BEGIN
    CALL sp_check_crew_editable(OLD.dep_no);
END$$

DELIMITER ;

-- ---------------------------------------------------------------------
-- 7. INDEXES FOR SEARCH SCREENS, REPORTS AND CONFLICT CHECKS
-- ---------------------------------------------------------------------
CREATE INDEX idx_requests_received      ON requests (received);
CREATE INDEX idx_requests_state         ON requests (reqstat, reqtype);
CREATE INDEX idx_requests_patref        ON requests (patref);
CREATE INDEX idx_reservations_amb_win   ON reservations (amb_no, planfrom, planto);
CREATE INDEX idx_reservations_planfrom  ON reservations (planfrom);
CREATE INDEX idx_reservations_req_state ON reservations (req_no, resstat);
CREATE INDEX idx_deployments_assigned   ON deployments (assigned);
CREATE INDEX idx_deployments_amb_assign ON deployments (amb_no, assigned);
CREATE INDEX idx_deployments_req_state  ON deployments (req_no, depstat);
CREATE INDEX idx_personnel_name         ON personnel (lastname, frstname);

-- ---------------------------------------------------------------------
-- 8. VERIFY
-- ---------------------------------------------------------------------
SELECT TABLE_NAME, CONSTRAINT_TYPE, CONSTRAINT_NAME
FROM information_schema.TABLE_CONSTRAINTS
WHERE TABLE_SCHEMA = 'G16_ambulance'
ORDER BY TABLE_NAME, CONSTRAINT_TYPE, CONSTRAINT_NAME;

SELECT EVENT_OBJECT_TABLE, TRIGGER_NAME, ACTION_TIMING, EVENT_MANIPULATION
FROM information_schema.TRIGGERS
WHERE TRIGGER_SCHEMA = 'G16_ambulance'
ORDER BY EVENT_OBJECT_TABLE, TRIGGER_NAME;

