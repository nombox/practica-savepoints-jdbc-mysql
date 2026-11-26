-- =====================================================================
-- UD2 · Ejercicio tipo examen: patrón DAO genérico
-- Base de datos: gimnasio_dao (MySQL 8)
-- Ejecuta este script antes de lanzar App para partir siempre del
-- mismo estado inicial.
-- =====================================================================

DROP DATABASE IF EXISTS gimnasio_dao;
CREATE DATABASE gimnasio_dao CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci;
USE gimnasio_dao;

-- ---------------------------------------------------------------------
-- Tablas
-- ---------------------------------------------------------------------
CREATE TABLE actividad (
    id                 INT AUTO_INCREMENT PRIMARY KEY,
    nombre             VARCHAR(60)  NOT NULL UNIQUE,
    cuota              DECIMAL(6,2) NOT NULL,
    plazas_libres      INT          NOT NULL,
    requiere_taquilla  BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT ck_actividad_plazas CHECK (plazas_libres >= 0)
);

CREATE TABLE socio (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    dni         CHAR(9)      NOT NULL UNIQUE,
    nombre      VARCHAR(80)  NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    fecha_alta  DATE         NOT NULL,
    saldo       DECIMAL(8,2) NOT NULL DEFAULT 0,
    CONSTRAINT ck_socio_saldo CHECK (saldo >= 0)
);

-- Histórico de socios dados de baja (conservan el id que tenían en socio)
CREATE TABLE socio_baja (
    id          INT          PRIMARY KEY,
    dni         CHAR(9)      NOT NULL,
    nombre      VARCHAR(80)  NOT NULL,
    email       VARCHAR(100) NOT NULL,
    fecha_alta  DATE         NOT NULL,
    saldo       DECIMAL(8,2) NOT NULL,
    fecha_baja  DATE         NOT NULL,
    motivo      VARCHAR(100) NOT NULL
);

CREATE TABLE inscripcion (
    id_socio      INT  NOT NULL,
    id_actividad  INT  NOT NULL,
    fecha         DATE NOT NULL,
    estado        ENUM('PENDIENTE_PAGO', 'PAGADA') NOT NULL DEFAULT 'PENDIENTE_PAGO',
    PRIMARY KEY (id_socio, id_actividad),
    CONSTRAINT fk_inscripcion_socio     FOREIGN KEY (id_socio)     REFERENCES socio(id),
    CONSTRAINT fk_inscripcion_actividad FOREIGN KEY (id_actividad) REFERENCES actividad(id)
);

CREATE TABLE recibo (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    id_socio      INT          NOT NULL,
    id_actividad  INT          NOT NULL,
    concepto      ENUM('CUOTA', 'TAQUILLA') NOT NULL,
    importe       DECIMAL(6,2) NOT NULL,
    fecha         DATE         NOT NULL,
    CONSTRAINT fk_recibo_inscripcion FOREIGN KEY (id_socio, id_actividad)
        REFERENCES inscripcion(id_socio, id_actividad)
);

CREATE TABLE taquilla (
    numero    INT PRIMARY KEY,
    id_socio  INT NULL UNIQUE,              -- NULL = libre
    CONSTRAINT fk_taquilla_socio FOREIGN KEY (id_socio) REFERENCES socio(id)
);

-- ---------------------------------------------------------------------
-- Datos iniciales
-- ---------------------------------------------------------------------
INSERT INTO actividad (nombre, cuota, plazas_libres, requiere_taquilla) VALUES
    ('Spinning',  30.00, 5, FALSE),
    ('Natación',  45.00, 2, TRUE),      -- exige taquilla
    ('Yoga',      25.00, 0, FALSE),     -- LLENA
    ('Crossfit',  40.00, 3, FALSE);

INSERT INTO socio (dni, nombre, email, fecha_alta, saldo) VALUES
    ('11111111A', 'Ana Pérez',       'ana@gym.gal',    '2025-09-01', 100.00),
    ('22222222B', 'Brais Castro',    'brais@gym.gal',  '2025-10-01',  20.00),
    ('33333333C', 'Carmen Díaz',     'carmen@gym.gal', '2026-01-15',   0.00),
    ('44444444D', 'David Fernández', 'david@gym.gal',  '2026-03-10',  60.00),
    ('55555555E', 'Elena Gómez',     'elena@gym.gal',  '2026-06-20', 150.00);

INSERT INTO inscripcion (id_socio, id_actividad, fecha, estado) VALUES
    (1, 1, '2025-09-01', 'PAGADA'),     -- Ana en Spinning
    (2, 4, '2025-10-01', 'PAGADA');     -- Brais en Crossfit

INSERT INTO recibo (id_socio, id_actividad, concepto, importe, fecha) VALUES
    (1, 1, 'CUOTA', 30.00, '2025-09-01'),
    (2, 4, 'CUOTA', 40.00, '2025-10-01');

INSERT INTO taquilla (numero, id_socio) VALUES
    (1, 1),                              -- ocupada por Ana
    (2, NULL);                           -- la única libre

-- ---------------------------------------------------------------------
-- Procedimientos almacenados
-- ---------------------------------------------------------------------
DELIMITER //

-- Devuelve los socios inscritos en una actividad, ordenados por nombre.
CREATE PROCEDURE socios_de_actividad(IN p_id_actividad INT)
BEGIN
    SELECT s.id, s.dni, s.nombre, s.email, s.fecha_alta, s.saldo
      FROM socio s
      JOIN inscripcion i ON i.id_socio = s.id
     WHERE i.id_actividad = p_id_actividad
     ORDER BY s.nombre;
END //

-- Recarga el saldo (monedero) de un socio.
--   p_importe (INOUT): entra con el importe que se quiere recargar y sale
--                      con el importe realmente abonado.
--   p_saldo   (OUT):   saldo del socio tras la operación
--                      (NULL si el socio no existe).
-- Reglas:
--   - Si el socio no existe o el importe es NULL o <= 0, no se abona nada.
--   - Las recargas de 50 € o más tienen un 10 % extra de regalo.
--   - El saldo nunca puede superar 300 €: si se pasaría, se abona solo
--     lo necesario para llegar a 300.
CREATE PROCEDURE recargar_saldo(IN p_id_socio INT,
                                INOUT p_importe DECIMAL(8,2),
                                OUT p_saldo DECIMAL(8,2))
BEGIN
    DECLARE v_saldo DECIMAL(8,2);

    SET v_saldo = (SELECT saldo FROM socio WHERE id = p_id_socio);

    IF v_saldo IS NULL OR p_importe IS NULL OR p_importe <= 0 THEN
        SET p_importe = 0;
        SET p_saldo = v_saldo;
    ELSE
        IF p_importe >= 50 THEN
            SET p_importe = ROUND(p_importe * 1.10, 2);
        END IF;
        IF v_saldo + p_importe > 300 THEN
            SET p_importe = 300 - v_saldo;
        END IF;
        UPDATE socio SET saldo = saldo + p_importe WHERE id = p_id_socio;
        SET p_saldo = v_saldo + p_importe;
    END IF;
END //

DELIMITER ;

-- ---------------------------------------------------------------------
-- Pruebas rápidas desde MySQL Workbench (opcional)
-- ---------------------------------------------------------------------
-- CALL socios_de_actividad(1);
-- SET @imp = 100; CALL recargar_saldo(4, @imp, @saldo); SELECT @imp, @saldo;
