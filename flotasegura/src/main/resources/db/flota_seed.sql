-- =========================================================
-- FlotaSegura - realistic seed data
-- Target: PostgreSQL database flota_mantenimiento
-- Password for every seeded user: FlotaSegura2026 (BCrypt)
-- Safe to run on an empty database only (aborts if `rol` has rows).
-- =========================================================

BEGIN;

-- Abort if the database already contains seed data (avoids duplicates).
DO $$
BEGIN
    IF (SELECT COUNT(*) FROM rol) > 0 THEN
        RAISE EXCEPTION 'Seed aborted: table rol already has data.';
    END IF;
END $$;

-- ---------------------------------------------------------
-- ROLES
-- ---------------------------------------------------------
INSERT INTO rol (nombre, descripcion) VALUES
('Administrador', 'Control total del sistema y de la configuración.'),
('Jefe de Flota', 'Gestión de vehículos, planes de mantenimiento, órdenes y repuestos.'),
('Mecánico', 'Ejecución, actualización y cierre de las órdenes de trabajo.'),
('Conductor', 'Reporte de fallas y registro de lecturas de kilometraje.');

-- ---------------------------------------------------------
-- USERS
-- ---------------------------------------------------------
-- Todos los usuarios de prueba tienen la contraseña: FlotaSegura2026 (hash BCrypt)
INSERT INTO usuario (id_rol, nombres, apellidos, email, password_hash, nro_licencia, activo, fecha_creacion) VALUES
((SELECT id_rol FROM rol WHERE nombre = 'Administrador' LIMIT 1), 'Rosa Elena', 'Vargas Cárdenas', 'rosa.vargas@flotasegura.pe', '$2b$10$6iosT/13TxfiNjfpw9jDueMw1agZjT.9yK8CvOh5mvD2ybzEtAs.W', NULL, TRUE, TIMESTAMP '2025-11-10 09:15:00'),
((SELECT id_rol FROM rol WHERE nombre = 'Jefe de Flota' LIMIT 1), 'Miguel Ángel', 'Quispe Ramos', 'miguel.quispe@flotasegura.pe', '$2b$10$.w2h70kbO4/96wXJVB7bIuBJqkoT1NVHlidTyLUFKb4OE8grRQdyi', 'A-III 458921', TRUE, TIMESTAMP '2025-11-10 09:20:00'),
((SELECT id_rol FROM rol WHERE nombre = 'Mecánico' LIMIT 1), 'Luis Alberto', 'Huamán Torres', 'luis.huaman@flotasegura.pe', '$2b$10$j/vajxEo5Hdryou3Wgem1egAMa17DJyPgwTXZiaD3DnrvpTjXsmRq', NULL, TRUE, TIMESTAMP '2025-11-12 10:00:00'),
((SELECT id_rol FROM rol WHERE nombre = 'Mecánico' LIMIT 1), 'Jorge', 'Mendoza Flores', 'jorge.mendoza@flotasegura.pe', '$2b$10$pqh6i8KvBAOCWFmH/W3SiOVwg61Nh/DJl7v9Aj8bwg/Do5h0Tx2iW', NULL, TRUE, TIMESTAMP '2025-11-12 10:05:00'),
((SELECT id_rol FROM rol WHERE nombre = 'Conductor' LIMIT 1), 'Carlos Enrique', 'Rojas Pérez', 'carlos.rojas@flotasegura.pe', '$2b$10$1T5DVHlXFQ7rygJ.ViKqsOYEpbtZJzOKkgCySqSC.VecHnwKHKxL6', 'Q-45879213', TRUE, TIMESTAMP '2025-11-20 08:30:00'),
((SELECT id_rol FROM rol WHERE nombre = 'Conductor' LIMIT 1), 'Ana Lucía', 'Gutiérrez Salinas', 'ana.gutierrez@flotasegura.pe', '$2b$10$99VLwEAVENHSMz3PLnvlYObFp1wymU.DEgz2J3cz6prxHMWUnRXFi', 'Q-45879214', TRUE, TIMESTAMP '2025-11-20 08:35:00'),
((SELECT id_rol FROM rol WHERE nombre = 'Conductor' LIMIT 1), 'Pedro José', 'Ccahuana Mamani', 'pedro.ccahuana@flotasegura.pe', '$2b$10$/6.Bxf/RMyoFM5ceQdrpuebhEIHCu2uPe6h02pNzfJcRMymWDZjgO', 'Q-45879215', TRUE, TIMESTAMP '2025-11-21 08:40:00'),
((SELECT id_rol FROM rol WHERE nombre = 'Conductor' LIMIT 1), 'María Fernanda', 'Torres Aguilar', 'maria.torres@flotasegura.pe', '$2b$10$oVpqt78yhLELZLnK9OsrOehI6o/O1c27aqSb2wKDTHZbfdYhnvG2u', 'Q-45879216', TRUE, TIMESTAMP '2025-11-21 08:45:00');

-- ---------------------------------------------------------
-- VEHICLES
-- ---------------------------------------------------------
INSERT INTO vehiculo (id_conductor, placa, marca, modelo, anio, tipo, km_actual, estado) VALUES
((SELECT id_usuario FROM usuario WHERE email = 'carlos.rojas@flotasegura.pe'), 'V1A-723', 'Toyota', 'Hilux', 2021, 'Camioneta', 84200, 'ACTIVO'),
((SELECT id_usuario FROM usuario WHERE email = 'ana.gutierrez@flotasegura.pe'), 'C2B-489', 'Hyundai', 'H1', 2020, 'Minivan', 126500, 'ACTIVO'),
((SELECT id_usuario FROM usuario WHERE email = 'pedro.ccahuana@flotasegura.pe'), 'T3C-215', 'Isuzu', 'NPR', 2019, 'Camión', 158900, 'EN_TALLER'),
((SELECT id_usuario FROM usuario WHERE email = 'maria.torres@flotasegura.pe'), 'A4D-908', 'Mitsubishi', 'L200', 2022, 'Camioneta', 61300, 'ACTIVO'),
((SELECT id_usuario FROM usuario WHERE email = 'carlos.rojas@flotasegura.pe'), 'B5E-671', 'Nissan', 'Frontier', 2018, 'Camioneta', 187400, 'ACTIVO'),
(NULL, 'F6F-330', 'Toyota', 'Coaster', 2017, 'Minibús', 210000, 'INACTIVO');

-- ---------------------------------------------------------
-- VEHICLE DOCUMENTS
-- ---------------------------------------------------------
INSERT INTO documento_vehicular (id_vehiculo, tipo, numero, fecha_emision, fecha_vencimiento, archivo_url)
SELECT v.id_vehiculo, d.tipo, d.numero, d.emision, d.vencimiento, d.url
FROM (VALUES
    ('V1A-723', 'SOAT', 'SOAT-2026-001234', DATE '2026-01-15', DATE '2027-01-14', '/documentos/v1a-723/soat.pdf'),
    ('V1A-723', 'CITV', 'CITV-2026-045120', DATE '2026-03-10', DATE '2027-03-09', '/documentos/v1a-723/citv.pdf'),
    ('V1A-723', 'Tarjeta de Propiedad', 'TP-V1A-723', DATE '2021-06-01', NULL, '/documentos/v1a-723/tarjeta.pdf'),
    ('C2B-489', 'SOAT', 'SOAT-2025-009876', DATE '2025-12-20', DATE '2026-12-19', '/documentos/c2b-489/soat.pdf'),
    ('C2B-489', 'CITV', 'CITV-2026-077341', DATE '2026-06-15', DATE '2027-06-14', '/documentos/c2b-489/citv.pdf'),
    ('C2B-489', 'Tarjeta de Propiedad', 'TP-C2B-489', DATE '2020-09-12', NULL, '/documentos/c2b-489/tarjeta.pdf'),
    ('T3C-215', 'SOAT', 'SOAT-2025-004561', DATE '2025-11-30', DATE '2026-11-29', '/documentos/t3c-215/soat.pdf'),
    ('T3C-215', 'CITV', 'CITV-2026-033210', DATE '2026-02-01', DATE '2027-01-31', '/documentos/t3c-215/citv.pdf'),
    ('T3C-215', 'Tarjeta de Propiedad', 'TP-T3C-215', DATE '2019-04-20', NULL, '/documentos/t3c-215/tarjeta.pdf'),
    ('A4D-908', 'SOAT', 'SOAT-2026-002345', DATE '2026-02-10', DATE '2027-02-09', '/documentos/a4d-908/soat.pdf'),
    ('A4D-908', 'CITV', 'CITV-2026-081122', DATE '2026-08-01', DATE '2027-07-31', '/documentos/a4d-908/citv.pdf'),
    ('A4D-908', 'Tarjeta de Propiedad', 'TP-A4D-908', DATE '2022-03-15', NULL, '/documentos/a4d-908/tarjeta.pdf'),
    ('B5E-671', 'SOAT', 'SOAT-2026-003456', DATE '2026-05-05', DATE '2027-05-04', '/documentos/b5e-671/soat.pdf'),
    ('B5E-671', 'CITV', 'CITV-2026-090877', DATE '2026-09-20', DATE '2027-09-19', '/documentos/b5e-671/citv.pdf'),
    ('B5E-671', 'Tarjeta de Propiedad', 'TP-B5E-671', DATE '2018-11-30', NULL, '/documentos/b5e-671/tarjeta.pdf'),
    ('F6F-330', 'SOAT', 'SOAT-2025-007890', DATE '2025-12-01', DATE '2026-11-30', '/documentos/f6f-330/soat.pdf'),
    ('F6F-330', 'CITV', 'CITV-2025-012345', DATE '2025-10-10', DATE '2026-10-09', '/documentos/f6f-330/citv.pdf'),
    ('F6F-330', 'Tarjeta de Propiedad', 'TP-F6F-330', DATE '2017-02-18', NULL, '/documentos/f6f-330/tarjeta.pdf')
) AS d(placa, tipo, numero, emision, vencimiento, url)
JOIN vehiculo v ON v.placa = d.placa;

-- ---------------------------------------------------------
-- MILEAGE READINGS
-- ---------------------------------------------------------
INSERT INTO lectura_kilometraje (id_vehiculo, id_usuario, kilometraje, fecha_lectura)
SELECT v.id_vehiculo, u.id_usuario, l.km, l.fecha
FROM (VALUES
    ('V1A-723', 'carlos.rojas@flotasegura.pe', 82100, TIMESTAMP '2026-09-01 08:20:00'),
    ('V1A-723', 'carlos.rojas@flotasegura.pe', 83200, TIMESTAMP '2026-10-02 08:15:00'),
    ('V1A-723', 'carlos.rojas@flotasegura.pe', 84200, TIMESTAMP '2026-11-03 08:10:00'),
    ('C2B-489', 'ana.gutierrez@flotasegura.pe', 124000, TIMESTAMP '2026-10-15 07:50:00'),
    ('C2B-489', 'ana.gutierrez@flotasegura.pe', 126500, TIMESTAMP '2026-11-15 07:45:00'),
    ('T3C-215', 'pedro.ccahuana@flotasegura.pe', 158900, TIMESTAMP '2026-11-20 06:30:00'),
    ('A4D-908', 'maria.torres@flotasegura.pe', 59800, TIMESTAMP '2026-10-05 08:05:00'),
    ('A4D-908', 'maria.torres@flotasegura.pe', 61300, TIMESTAMP '2026-11-06 08:00:00'),
    ('B5E-671', 'carlos.rojas@flotasegura.pe', 187400, TIMESTAMP '2026-11-25 09:00:00')
) AS l(placa, email, km, fecha)
JOIN vehiculo v ON v.placa = l.placa
JOIN usuario u ON u.email = l.email;

-- ---------------------------------------------------------
-- MAINTENANCE PLANS
-- ---------------------------------------------------------
INSERT INTO plan_mantenimiento (nombre, tipo_vehiculo, intervalo_km, intervalo_dias, tolerancia_km, activo) VALUES
('Cambio de aceite y filtro', NULL, 10000, 180, 500, TRUE),
('Mantenimiento preventivo 10K', NULL, 10000, 180, 500, TRUE),
('Mantenimiento mayor 40K', NULL, 40000, 365, 1000, TRUE),
('Revisión de frenos', NULL, 20000, 240, 800, TRUE),
('Alineación y balanceo', NULL, 10000, 180, 300, TRUE);

-- ---------------------------------------------------------
-- MAINTENANCE SCHEDULES
-- ---------------------------------------------------------
INSERT INTO programacion_mantenimiento (id_vehiculo, id_plan, ultimo_km, ultima_fecha, proximo_km, proxima_fecha, estado)
SELECT v.id_vehiculo, p.id_plan, x.ultimo_km, x.ultima_fecha, x.proximo_km, x.proxima_fecha, x.estado
FROM (VALUES
    ('V1A-723', 'Cambio de aceite y filtro', 80000, DATE '2025-08-15', 90000, DATE '2026-02-11', 'PROXIMO'),
    ('V1A-723', 'Revisión de frenos', 70000, DATE '2025-05-10', 90000, DATE '2026-01-05', 'PROXIMO'),
    ('C2B-489', 'Cambio de aceite y filtro', 120000, DATE '2025-11-01', 130000, DATE '2026-04-30', 'PENDIENTE'),
    ('T3C-215', 'Mantenimiento mayor 40K', 120000, DATE '2025-03-01', 160000, DATE '2026-03-01', 'VENCIDO'),
    ('A4D-908', 'Cambio de aceite y filtro', 60000, DATE '2026-01-20', 70000, DATE '2026-07-19', 'PENDIENTE'),
    ('B5E-671', 'Revisión de frenos', 170000, DATE '2025-09-01', 190000, DATE '2026-04-29', 'PROXIMO'),
    ('F6F-330', 'Mantenimiento mayor 40K', 200000, DATE '2025-02-10', 240000, DATE '2026-02-09', 'VENCIDO')
) AS x(placa, plan, ultimo_km, ultima_fecha, proximo_km, proxima_fecha, estado)
JOIN vehiculo v ON v.placa = x.placa
JOIN plan_mantenimiento p ON p.nombre = x.plan;

-- ---------------------------------------------------------
-- FAILURE REPORTS
-- ---------------------------------------------------------
INSERT INTO reporte_falla (id_vehiculo, id_conductor, descripcion, severidad, foto_url, fecha_reporte, estado)
SELECT v.id_vehiculo, u.id_usuario, r.descripcion, r.severidad, r.foto, r.fecha, r.estado
FROM (VALUES
    ('T3C-215', 'pedro.ccahuana@flotasegura.pe', 'Fuga de aceite en el cárter del motor; se observa goteo constante en la zona baja.', 'ALTA', '/uploads/fallas/t3c-215-fuga-aceite.jpg', TIMESTAMP '2026-11-28 16:45:00', 'ABIERTO'),
    ('C2B-489', 'ana.gutierrez@flotasegura.pe', 'Ruido metálico al frenar en las ruedas delanteras, más notorio en frenadas bruscas.', 'MEDIA', NULL, TIMESTAMP '2026-12-01 09:10:00', 'ABIERTO'),
    ('V1A-723', 'carlos.rojas@flotasegura.pe', 'Faro delantero derecho con falla intermitente.', 'BAJA', '/uploads/fallas/v1a-723-faro.jpg', TIMESTAMP '2026-10-20 18:30:00', 'CERRADO'),
    ('B5E-671', 'carlos.rojas@flotasegura.pe', 'Golpeteo en la suspensión trasera al circular en terreno irregular.', 'MEDIA', NULL, TIMESTAMP '2026-12-03 07:55:00', 'ABIERTO')
) AS r(placa, email, descripcion, severidad, foto, fecha, estado)
JOIN vehiculo v ON v.placa = r.placa
JOIN usuario u ON u.email = r.email;

-- ---------------------------------------------------------
-- WORK ORDERS
-- ---------------------------------------------------------
INSERT INTO orden_trabajo (id_vehiculo, id_programacion, id_reporte, id_mecanico, codigo, tipo, estado, km_ingreso, costo_mano_obra, costo_total, fecha_apertura, fecha_cierre) VALUES
(
    (SELECT id_vehiculo FROM vehiculo WHERE placa = 'V1A-723'),
    (SELECT pg.id_programacion FROM programacion_mantenimiento pg
        JOIN vehiculo v ON v.id_vehiculo = pg.id_vehiculo
        JOIN plan_mantenimiento p ON p.id_plan = pg.id_plan
        WHERE v.placa = 'V1A-723' AND p.nombre = 'Cambio de aceite y filtro' LIMIT 1),
    NULL,
    (SELECT id_usuario FROM usuario WHERE email = 'luis.huaman@flotasegura.pe'),
    'OT-2026-0001', 'PREVENTIVA', 'CERRADA', 80000, 120.00, 120.00,
    TIMESTAMP '2025-08-15 09:00:00', TIMESTAMP '2025-08-15 15:30:00'
),
(
    (SELECT id_vehiculo FROM vehiculo WHERE placa = 'C2B-489'),
    NULL,
    (SELECT rf.id_reporte FROM reporte_falla rf
        JOIN vehiculo v ON v.id_vehiculo = rf.id_vehiculo
        WHERE v.placa = 'C2B-489' AND rf.estado = 'ABIERTO' LIMIT 1),
    (SELECT id_usuario FROM usuario WHERE email = 'jorge.mendoza@flotasegura.pe'),
    'OT-2026-0002', 'CORRECTIVA', 'ABIERTA', 126500, 150.00, 150.00,
    TIMESTAMP '2026-12-01 10:00:00', NULL
),
(
    (SELECT id_vehiculo FROM vehiculo WHERE placa = 'T3C-215'),
    NULL,
    (SELECT rf.id_reporte FROM reporte_falla rf
        JOIN vehiculo v ON v.id_vehiculo = rf.id_vehiculo
        WHERE v.placa = 'T3C-215' AND rf.estado = 'ABIERTO' LIMIT 1),
    (SELECT id_usuario FROM usuario WHERE email = 'luis.huaman@flotasegura.pe'),
    'OT-2026-0003', 'CORRECTIVA', 'EN_PROCESO', 158900, 300.00, 300.00,
    TIMESTAMP '2026-11-28 11:00:00', NULL
),
(
    (SELECT id_vehiculo FROM vehiculo WHERE placa = 'B5E-671'),
    (SELECT pg.id_programacion FROM programacion_mantenimiento pg
        JOIN vehiculo v ON v.id_vehiculo = pg.id_vehiculo
        JOIN plan_mantenimiento p ON p.id_plan = pg.id_plan
        WHERE v.placa = 'B5E-671' AND p.nombre = 'Revisión de frenos' LIMIT 1),
    NULL,
    (SELECT id_usuario FROM usuario WHERE email = 'jorge.mendoza@flotasegura.pe'),
    'OT-2026-0004', 'PREVENTIVA', 'CERRADA', 170000, 200.00, 200.00,
    TIMESTAMP '2025-09-01 08:00:00', TIMESTAMP '2025-09-01 17:00:00'
),
(
    (SELECT id_vehiculo FROM vehiculo WHERE placa = 'A4D-908'),
    (SELECT pg.id_programacion FROM programacion_mantenimiento pg
        JOIN vehiculo v ON v.id_vehiculo = pg.id_vehiculo
        JOIN plan_mantenimiento p ON p.id_plan = pg.id_plan
        WHERE v.placa = 'A4D-908' AND p.nombre = 'Cambio de aceite y filtro' LIMIT 1),
    NULL,
    (SELECT id_usuario FROM usuario WHERE email = 'luis.huaman@flotasegura.pe'),
    'OT-2026-0005', 'PREVENTIVA', 'ABIERTA', 61300, 180.00, 180.00,
    TIMESTAMP '2026-12-04 09:30:00', NULL
);

-- ---------------------------------------------------------
-- WORK ORDER STATUS HISTORY
-- ---------------------------------------------------------
INSERT INTO historial_estado_orden (id_orden, id_usuario, estado_anterior, estado_nuevo, comentario, fecha)
SELECT o.id_orden, u.id_usuario, h.ant, h.nuevo, h.comentario, h.fecha
FROM (VALUES
    ('OT-2026-0001', 'luis.huaman@flotasegura.pe', NULL::varchar, 'ABIERTA', 'Orden preventiva generada desde la programación.', TIMESTAMP '2025-08-15 09:00:00'),
    ('OT-2026-0001', 'luis.huaman@flotasegura.pe', 'ABIERTA', 'EN_PROCESO', 'Inicio de trabajos en taller.', TIMESTAMP '2025-08-15 10:00:00'),
    ('OT-2026-0001', 'luis.huaman@flotasegura.pe', 'EN_PROCESO', 'CERRADA', 'Servicio culminado y verificado.', TIMESTAMP '2025-08-15 15:30:00'),
    ('OT-2026-0002', 'jorge.mendoza@flotasegura.pe', NULL::varchar, 'ABIERTA', 'Orden correctiva generada por reporte de falla.', TIMESTAMP '2026-12-01 10:00:00'),
    ('OT-2026-0003', 'luis.huaman@flotasegura.pe', NULL::varchar, 'ABIERTA', 'Orden correctiva generada por reporte de falla.', TIMESTAMP '2026-11-28 11:00:00'),
    ('OT-2026-0003', 'luis.huaman@flotasegura.pe', 'ABIERTA', 'EN_PROCESO', 'Vehículo ingresado a taller para diagnóstico.', TIMESTAMP '2026-11-28 14:00:00'),
    ('OT-2026-0004', 'jorge.mendoza@flotasegura.pe', NULL::varchar, 'ABIERTA', 'Orden preventiva generada desde la programación.', TIMESTAMP '2025-09-01 08:00:00'),
    ('OT-2026-0004', 'jorge.mendoza@flotasegura.pe', 'ABIERTA', 'EN_PROCESO', 'Inicio de revisión de frenos.', TIMESTAMP '2025-09-01 09:30:00'),
    ('OT-2026-0004', 'jorge.mendoza@flotasegura.pe', 'EN_PROCESO', 'CERRADA', 'Cambio de pastillas y purga de frenos completado.', TIMESTAMP '2025-09-01 17:00:00'),
    ('OT-2026-0005', 'luis.huaman@flotasegura.pe', NULL::varchar, 'ABIERTA', 'Orden preventiva generada desde la programación.', TIMESTAMP '2026-12-04 09:30:00')
) AS h(codigo, email, ant, nuevo, comentario, fecha)
JOIN orden_trabajo o ON o.codigo = h.codigo
JOIN usuario u ON u.email = h.email;

-- ---------------------------------------------------------
-- SPARE PARTS CATALOG
-- ---------------------------------------------------------
INSERT INTO repuesto (codigo, nombre, unidad_medida, stock_actual, stock_minimo, costo_unitario) VALUES
('REP-001', 'Filtro de aceite', 'UND', 24, 10, 35.00),
('REP-002', 'Aceite de motor 15W-40 (galón)', 'GAL', 40, 15, 89.90),
('REP-003', 'Pastillas de freno delanteras', 'JGO', 12, 6, 145.00),
('REP-004', 'Filtro de aire', 'UND', 18, 8, 55.00),
('REP-005', 'Bujías (juego x4)', 'JGO', 9, 10, 72.50),
('REP-006', 'Correa de distribución', 'UND', 5, 3, 210.00),
('REP-007', 'Refrigerante concentrado (galón)', 'GAL', 14, 6, 48.00),
('REP-008', 'Amortiguadores traseros (par)', 'PAR', 4, 4, 380.00),
('REP-009', 'Foco halógeno H4', 'UND', 30, 10, 18.50);

-- ---------------------------------------------------------
-- INVENTORY MOVEMENTS
-- ---------------------------------------------------------
INSERT INTO movimiento_inventario (id_repuesto, id_usuario, tipo, cantidad, motivo, fecha)
SELECT r.id_repuesto, u.id_usuario, m.tipo, m.cantidad, m.motivo, m.fecha
FROM (VALUES
    -- Initial purchases: quantity chosen so that initial - salidas = current stock_actual.
    ('REP-001', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 26, 'Compra inicial de inventario', TIMESTAMP '2025-01-15 10:00:00'),
    ('REP-002', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 42, 'Compra inicial de inventario', TIMESTAMP '2025-01-15 10:05:00'),
    ('REP-003', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 13, 'Compra inicial de inventario', TIMESTAMP '2025-01-15 10:10:00'),
    ('REP-004', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 18, 'Compra inicial de inventario', TIMESTAMP '2025-01-15 10:15:00'),
    ('REP-006', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 5, 'Compra inicial de inventario', TIMESTAMP '2025-01-15 10:20:00'),
    ('REP-007', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 15, 'Compra inicial de inventario', TIMESTAMP '2025-01-15 10:25:00'),
    ('REP-008', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 4, 'Compra inicial de inventario', TIMESTAMP '2025-01-15 10:30:00'),
    ('REP-009', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 30, 'Compra inicial de inventario', TIMESTAMP '2025-01-15 10:35:00'),
    -- Consumption linked to work orders.
    ('REP-001', 'luis.huaman@flotasegura.pe', 'SALIDA', 1, 'Consumo en OT-2026-0001', TIMESTAMP '2025-08-15 11:00:00'),
    ('REP-002', 'luis.huaman@flotasegura.pe', 'SALIDA', 1, 'Consumo en OT-2026-0001', TIMESTAMP '2025-08-15 11:05:00'),
    ('REP-003', 'jorge.mendoza@flotasegura.pe', 'SALIDA', 1, 'Consumo en OT-2026-0004', TIMESTAMP '2025-09-01 11:00:00'),
    ('REP-007', 'jorge.mendoza@flotasegura.pe', 'SALIDA', 1, 'Consumo en OT-2026-0004', TIMESTAMP '2025-09-01 11:10:00'),
    ('REP-001', 'luis.huaman@flotasegura.pe', 'SALIDA', 1, 'Consumo en OT-2026-0003', TIMESTAMP '2026-11-28 15:35:00'),
    ('REP-002', 'luis.huaman@flotasegura.pe', 'SALIDA', 1, 'Consumo en OT-2026-0003', TIMESTAMP '2026-11-28 15:30:00'),
    ('REP-005', 'miguel.quispe@flotasegura.pe', 'ENTRADA', 9, 'Reposición de stock', TIMESTAMP '2026-11-20 09:00:00')
) AS m(codigo, email, tipo, cantidad, motivo, fecha)
JOIN repuesto r ON r.codigo = m.codigo
JOIN usuario u ON u.email = m.email;

-- ---------------------------------------------------------
-- WORK ORDER SPARE-PART DETAILS
-- ---------------------------------------------------------
INSERT INTO detalle_orden_repuesto (id_orden, id_repuesto, cantidad, costo_unitario, subtotal)
SELECT o.id_orden, r.id_repuesto, d.cantidad, r.costo_unitario, d.cantidad * r.costo_unitario
FROM (VALUES
    ('OT-2026-0001', 'REP-001', 1),
    ('OT-2026-0001', 'REP-002', 1),
    ('OT-2026-0003', 'REP-001', 1),
    ('OT-2026-0003', 'REP-002', 1),
    ('OT-2026-0004', 'REP-003', 1),
    ('OT-2026-0004', 'REP-007', 1)
) AS d(codigo, rep, cantidad)
JOIN orden_trabajo o ON o.codigo = d.codigo
JOIN repuesto r ON r.codigo = d.rep;

-- Recompute order totals = labor cost + spare-part subtotals.
UPDATE orden_trabajo o
SET costo_total = o.costo_mano_obra
    + COALESCE((SELECT SUM(d.subtotal) FROM detalle_orden_repuesto d WHERE d.id_orden = o.id_orden), 0);

-- ---------------------------------------------------------
-- ALERTS
-- ---------------------------------------------------------
INSERT INTO alerta (id_vehiculo, tipo, nivel, mensaje, fecha_generacion, atendida)
SELECT v.id_vehiculo, a.tipo, a.nivel, a.mensaje, a.fecha, a.atendida
FROM (VALUES
    ('T3C-215', 'DOCUMENTO', 'ALTA', 'El SOAT del vehículo T3C-215 se encuentra vencido desde el 29/11/2026.', TIMESTAMP '2026-12-01 06:00:00', FALSE),
    ('C2B-489', 'DOCUMENTO', 'MEDIA', 'El SOAT del vehículo C2B-489 vence el 19/12/2026.', TIMESTAMP '2026-12-02 06:00:00', FALSE),
    ('T3C-215', 'MANTENIMIENTO', 'ALTA', 'El mantenimiento mayor del vehículo T3C-215 está vencido (límite 160,000 km / 01/03/2026).', TIMESTAMP '2026-12-01 06:05:00', FALSE),
    ('B5E-671', 'MANTENIMIENTO', 'MEDIA', 'El vehículo B5E-671 se aproxima a su revisión de frenos (programada para 190,000 km).', TIMESTAMP '2026-12-03 06:10:00', FALSE),
    ('A4D-908', 'DOCUMENTO', 'MEDIA', 'La revisión técnica (CITV) del vehículo A4D-908 vence el 31/07/2027; programar renovación.', TIMESTAMP '2026-12-04 06:15:00', FALSE),
    ('V1A-723', 'DOCUMENTO', 'BAJA', 'El SOAT del vehículo V1A-723 fue renovado hasta el 14/01/2027.', TIMESTAMP '2026-01-16 07:00:00', TRUE)
) AS a(placa, tipo, nivel, mensaje, fecha, atendida)
JOIN vehiculo v ON v.placa = a.placa;

COMMIT;
