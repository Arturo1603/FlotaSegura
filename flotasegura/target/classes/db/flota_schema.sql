-- =========================================================
-- Base de datos: gestión de flota y mantenimiento vehicular
-- Motor: PostgreSQL
-- =========================================================

-- ---------------------------------------------------------
-- ROLES Y USUARIOS
-- ---------------------------------------------------------
CREATE TABLE rol (
    id_rol       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre       VARCHAR(30) NOT NULL,
    descripcion  VARCHAR(150)
);

CREATE TABLE usuario (
    id_usuario      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_rol          BIGINT NOT NULL REFERENCES rol(id_rol),
    nombres         VARCHAR(80) NOT NULL,
    apellidos       VARCHAR(80) NOT NULL,
    email           VARCHAR(120) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    nro_licencia    VARCHAR(20),
    activo          BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------
-- VEHÍCULOS
-- ---------------------------------------------------------
CREATE TABLE vehiculo (
    id_vehiculo   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_conductor  BIGINT REFERENCES usuario(id_usuario),
    placa         VARCHAR(10) NOT NULL UNIQUE,
    marca         VARCHAR(40) NOT NULL,
    modelo        VARCHAR(40) NOT NULL,
    anio          INT,
    tipo          VARCHAR(20) NOT NULL,
    km_actual     INT NOT NULL DEFAULT 0,
    estado        VARCHAR(20) NOT NULL DEFAULT 'ACTIVO'
);

CREATE TABLE documento_vehicular (
    id_documento      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_vehiculo       BIGINT NOT NULL REFERENCES vehiculo(id_vehiculo),
    tipo              VARCHAR(30) NOT NULL,
    numero            VARCHAR(40),
    fecha_emision     DATE,
    fecha_vencimiento DATE,
    archivo_url       VARCHAR(255)
);

CREATE TABLE lectura_kilometraje (
    id_lectura       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_vehiculo      BIGINT NOT NULL REFERENCES vehiculo(id_vehiculo),
    id_usuario       BIGINT NOT NULL REFERENCES usuario(id_usuario),
    kilometraje      INT NOT NULL,
    fecha_lectura    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------
-- MANTENIMIENTO PREVENTIVO
-- ---------------------------------------------------------
CREATE TABLE plan_mantenimiento (
    id_plan          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre           VARCHAR(80) NOT NULL,
    tipo_vehiculo    VARCHAR(20),
    intervalo_km     INT,
    intervalo_dias   INT,
    tolerancia_km    INT DEFAULT 0,
    activo           BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE programacion_mantenimiento (
    id_programacion  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_vehiculo      BIGINT NOT NULL REFERENCES vehiculo(id_vehiculo),
    id_plan          BIGINT NOT NULL REFERENCES plan_mantenimiento(id_plan),
    ultimo_km        INT,
    ultima_fecha     DATE,
    proximo_km       INT,
    proxima_fecha    DATE,
    estado           VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
);

-- ---------------------------------------------------------
-- FALLAS Y ÓRDENES DE TRABAJO
-- ---------------------------------------------------------
CREATE TABLE reporte_falla (
    id_reporte      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_vehiculo     BIGINT NOT NULL REFERENCES vehiculo(id_vehiculo),
    id_conductor    BIGINT NOT NULL REFERENCES usuario(id_usuario),
    descripcion     VARCHAR(500) NOT NULL,
    severidad       VARCHAR(10) NOT NULL,
    foto_url        VARCHAR(255),
    fecha_reporte   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado          VARCHAR(20) NOT NULL DEFAULT 'ABIERTO'
);

CREATE TABLE orden_trabajo (
    id_orden            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_vehiculo         BIGINT NOT NULL REFERENCES vehiculo(id_vehiculo),
    id_programacion     BIGINT REFERENCES programacion_mantenimiento(id_programacion),
    id_reporte          BIGINT REFERENCES reporte_falla(id_reporte),
    id_mecanico         BIGINT NOT NULL REFERENCES usuario(id_usuario),
    codigo              VARCHAR(15) NOT NULL UNIQUE,
    tipo                VARCHAR(12) NOT NULL,
    estado              VARCHAR(15) NOT NULL DEFAULT 'ABIERTA',
    km_ingreso          INT,
    costo_mano_obra     DECIMAL(10,2) NOT NULL DEFAULT 0,
    costo_total         DECIMAL(10,2) NOT NULL DEFAULT 0,
    fecha_apertura      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre        TIMESTAMP
);

CREATE TABLE historial_estado_orden (
    id_historial     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_orden         BIGINT NOT NULL REFERENCES orden_trabajo(id_orden),
    id_usuario       BIGINT NOT NULL REFERENCES usuario(id_usuario),
    estado_anterior  VARCHAR(15),
    estado_nuevo     VARCHAR(15) NOT NULL,
    comentario       VARCHAR(255),
    fecha            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------
-- INVENTARIO DE REPUESTOS
-- ---------------------------------------------------------
CREATE TABLE repuesto (
    id_repuesto     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo          VARCHAR(20) NOT NULL UNIQUE,
    nombre          VARCHAR(100) NOT NULL,
    unidad_medida   VARCHAR(10),
    stock_actual    INT NOT NULL DEFAULT 0,
    stock_minimo    INT NOT NULL DEFAULT 0,
    costo_unitario  DECIMAL(10,2) NOT NULL DEFAULT 0
);

CREATE TABLE detalle_orden_repuesto (
    id_detalle      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_orden        BIGINT NOT NULL REFERENCES orden_trabajo(id_orden),
    id_repuesto     BIGINT NOT NULL REFERENCES repuesto(id_repuesto),
    cantidad        INT NOT NULL,
    costo_unitario  DECIMAL(10,2) NOT NULL,
    subtotal        DECIMAL(10,2) NOT NULL
);

CREATE TABLE movimiento_inventario (
    id_movimiento   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_repuesto     BIGINT NOT NULL REFERENCES repuesto(id_repuesto),
    id_usuario      BIGINT NOT NULL REFERENCES usuario(id_usuario),
    tipo            VARCHAR(10) NOT NULL,   -- ENTRADA / SALIDA
    cantidad        INT NOT NULL,
    motivo          VARCHAR(150),
    fecha           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------
-- ALERTAS
-- ---------------------------------------------------------
CREATE TABLE alerta (
    id_alerta          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_vehiculo        BIGINT NOT NULL REFERENCES vehiculo(id_vehiculo),
    tipo               VARCHAR(30) NOT NULL,
    nivel              VARCHAR(10) NOT NULL,
    mensaje            VARCHAR(255) NOT NULL,
    fecha_generacion   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atendida           BOOLEAN NOT NULL DEFAULT FALSE
);

-- ---------------------------------------------------------
-- ÍNDICES PARA CONSULTAS FRECUENTES
-- ---------------------------------------------------------
CREATE INDEX idx_vehiculo_conductor       ON vehiculo(id_conductor);
CREATE INDEX idx_prog_vehiculo            ON programacion_mantenimiento(id_vehiculo);
CREATE INDEX idx_lectura_vehiculo         ON lectura_kilometraje(id_vehiculo);
CREATE INDEX idx_reporte_vehiculo         ON reporte_falla(id_vehiculo);
CREATE INDEX idx_orden_vehiculo           ON orden_trabajo(id_vehiculo);
CREATE INDEX idx_orden_mecanico           ON orden_trabajo(id_mecanico);
CREATE INDEX idx_historial_orden          ON historial_estado_orden(id_orden);
CREATE INDEX idx_detalle_orden            ON detalle_orden_repuesto(id_orden);
CREATE INDEX idx_mov_repuesto             ON movimiento_inventario(id_repuesto);
CREATE INDEX idx_alerta_vehiculo          ON alerta(id_vehiculo);
CREATE INDEX idx_documento_vehiculo       ON documento_vehicular(id_vehiculo);
