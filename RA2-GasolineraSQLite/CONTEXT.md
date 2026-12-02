## Premisa

Esta versión únicamente trabaja con JDBC. Su objetivo es conocer y aprender sobre el uso del Driver JDBC.
El objetivo de esta aplicación es gestionar los datos de varias gasolineras, cada una con sus respectivos clientes y pagos, utilizando una base de datos SQLite.

## Estructura del proyecto

```text
├── RA2-GasolineraSQLite/
│   ├── datos/
│   │   ├── clientes.csv
│   │   ├── clientes.json
│   │   ├── pagos.csv
│   │   └── pagos.json
│   │
│   ├── lib/
│   │   └── sqlite-jdbc-3.54.1.0.jar
│   │
│   ├── src/
│   │   ├── AltaEstacion.java
│   │   ├── Cliente.java
│   │   ├── Combustible.java
│   │   ├── ComparadorIDCliente.java
│   │   ├── ComparadorIDPagos.java
│   │   ├── ConexionActiva.java
│   │   ├── DatosFiscales.java
│   │   ├── EstadoSurtidor.java
│   │   ├── FichaFacturacion.java
│   │   ├── Gasolinera.java
│   │   ├── GestorArchivoCSV.java
│   │   ├── GestorArchivoJSON.java
│   │   ├── GestorArchivos.java
│   │   ├── GestorCliente.java
│   │   ├── GestorConexion.java
│   │   ├── GestorPago.java
│   │   ├── GestorSQLite.java
│   │   ├── GestorTexto.java
│   │   ├── Main.java
│   │   ├── Menu.java
│   │   ├── MigraCSVToJson.java
│   │   ├── Pago.java
│   │   ├── RepositorioJDBC.java
│   │   └── Surtidor.java
│   │
│   ├── .gitignore
│   ├── CONTEXT.md
│   ├── Gasolinera.iml
│   └── gasolinera.sqlite
```

## Convenciones del repositorio

* Java 21
* Uso **exclusivo** de Driver JDBC para gestión de datos
* Uso de clases Gestor para administrar diversos aspectos (GestorConexion, GestorTexto, GestorCliente, GestorPago, etc)

## Decisiones de diseño

Estas decisiones se mantienen como referencia para futuras ampliaciones:

* **JDBC exclusivo**: `RepositorioJDBC` define el contrato y `GestorSQLite` lo implementa con `java.sql`. Las clases de CSV/JSON no participan en el flujo normal.
* **Una sola base de datos**: `gasolinera.sqlite` contiene todas las estaciones. `gasolinera` es la entidad raíz y las demás tablas se relacionan con ella mediante claves foráneas.
* **IDs globales**: `cliente` y `pago` usan `INTEGER PRIMARY KEY AUTOINCREMENT`; el ID se recupera con `getGeneratedKeys()` y se copia al objeto de dominio.
* **Fechas**: `Gasolinera.fechaApertura` usa `LocalDate` y se guarda como texto ISO. `Pago` conserva `java.util.Date` por compatibilidad con el código existente.
* **Sesión de trabajo**: `ConexionActiva` guarda la conexión JDBC y la gasolinera seleccionada. `Main` abre y cierra la conexión; las operaciones de clientes, pagos y surtidores exigen una estación activa.
* **Ficha de facturación 1:1**: `ficha_facturacion.codigo_gasolinera` es `NOT NULL UNIQUE`, por lo que cada estación tiene como máximo una ficha y cada ficha pertenece a una única estación. El código de configuración es la clave que usa soporte para localizarla.
* **Alta atómica**: `AltaEstacion` agrupa estación, ficha y al menos un surtidor. `guardarAltaEstacion` ejecuta todos los `INSERT` en una transacción con `commit()` y `rollback()`; no existe un método público que cree una estación sin ficha.
* **Ficha ≠ datos fiscales**: la ficha solo configura la emisión de documentos (serie, siguiente número y pie). Los datos fiscales (`DatosFiscales`) son una entidad separada, opcional y compartible por varias estaciones mediante `gasolinera.codigo_datos_fiscales`.
* **Surtidores**: `codigo_equipo` es clave primaria y, por tanto, único en toda la empresa. `numero_visible` solo es único dentro de cada estación mediante `UNIQUE (codigo_gasolinera, numero_visible)`. Los estados son `OPERATIVO`, `AVERIADO` y `MANTENIMIENTO`.
* **Pertenencia y baja**: un surtidor siempre pertenece a una estación; averiarlo o ponerlo en mantenimiento es un `UPDATE` de estado, nunca un borrado. `eliminarSurtidor` rechaza la operación si dejaría la estación sin surtidores.
* **Esquema evolutivo**: `crearEsquema()` es idempotente. Si la tabla `gasolinera` ya existía sin la columna opcional `codigo_datos_fiscales`, se añade con `ALTER TABLE` tras comprobarla con `PRAGMA table_info`.
* **Compatibilidad**: `MigraCSVToJson`, `GestorArchivoCSV` y `GestorArchivoJSON` se conservan intactos para una futura migración, aunque el flujo actual sea JDBC.
* **Proceso de trabajo**: no se hacen commits sin permiso del usuario. El registro `PROMPTS.md` se actualiza al final de cada sesión Build, antes de cualquier commit.

## Contexto previo

Este proyecto ha sido modificado para arreglar algunos problemas de estructura y planteamiento. Permanecen dos clases de gestión de archivos CSV y JSON que no se usan, pero se deben mantener para futura compatibilidad (el programa debe poder cambiarse a cualquiera de estos archivos si se necesita o se desea).
