-- ---------------------------------------------------------------------------
-- Migración: ventas_productos (@ManyToMany) -> ventas_detalles (con cantidad)
-- ---------------------------------------------------------------------------
--
-- POR QUÉ
-- La relación Venta-Producto pasó de @ManyToMany a la entidad VentaDetalle,
-- que agrega la columna `cantidad`. La tabla vieja no tenía dónde guardarla,
-- así que cada producto figuraba una sola vez por venta y siempre se vendía
-- de a una unidad.
--
-- Con spring.jpa.hibernate.ddl-auto=update, Hibernate crea ventas_detalles al
-- arrancar pero NO copia nada ni borra la tabla anterior: las ventas ya
-- registradas se verían sin productos y con su total sin respaldo. Este script
-- hace esa copia.
--
-- CÓMO CORRERLO
--   mysql -u <usuario> -p <base> < migracion-ventas-detalles.sql
--
-- Se puede ejecutar antes o después de arrancar la app: el CREATE TABLE es
-- IF NOT EXISTS y el INSERT no duplica filas si se corre dos veces.
-- Hacé un backup antes:  mysqldump -u <usuario> -p <base> > backup.sql
-- ---------------------------------------------------------------------------

START TRANSACTION;

-- 1. Tabla nueva. Definición alineada con la entidad VentaDetalle, para que
--    ddl-auto=update no tenga nada que ajustar después.
CREATE TABLE IF NOT EXISTS ventas_detalles (
    id_detalle      BIGINT NOT NULL AUTO_INCREMENT,
    codigo_venta    BIGINT NOT NULL,
    codigo_producto BIGINT NOT NULL,
    cantidad        DOUBLE NOT NULL,
    PRIMARY KEY (id_detalle),
    CONSTRAINT uk_venta_producto UNIQUE (codigo_venta, codigo_producto),
    CONSTRAINT fk_detalle_venta FOREIGN KEY (codigo_venta)
        REFERENCES ventas (codigo_venta),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (codigo_producto)
        REFERENCES productos (codigo_producto)
) ENGINE = InnoDB;

-- 2. Copia de los datos históricos.
--
--    cantidad = 1 porque es exactamente lo que representaba cada fila del
--    modelo viejo: una unidad. El total ya guardado en `ventas` se calculó
--    así, de modo que los totales siguen cuadrando.
--
--    El NOT EXISTS hace el script repetible: si ya se corrió, no inserta de
--    nuevo (y el unique constraint lo frenaría igual).
INSERT INTO ventas_detalles (codigo_venta, codigo_producto, cantidad)
SELECT vp.codigo_venta, vp.codigo_producto, 1
FROM ventas_productos vp
WHERE NOT EXISTS (
    SELECT 1 FROM ventas_detalles vd
    WHERE vd.codigo_venta = vp.codigo_venta
      AND vd.codigo_producto = vp.codigo_producto
);

COMMIT;

-- 3. Verificación. Los dos conteos tienen que coincidir antes de seguir.
SELECT
    (SELECT COUNT(*) FROM ventas_productos) AS filas_viejas,
    (SELECT COUNT(*) FROM ventas_detalles)  AS filas_nuevas;

-- 4. Recién cuando el paso 3 dé igual, se puede tirar la tabla vieja.
--    Queda comentado a propósito: es la única copia de los datos originales y
--    un DROP no se deshace. Descomentalo cuando hayas verificado.
--
-- DROP TABLE ventas_productos;
