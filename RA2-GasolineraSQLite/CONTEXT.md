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
│   │   ├── Cliente.java
│   │   ├── Combustible.java
│   │   ├── ComparadorIDCliente.java
│   │   ├── ComparadorIDPagos.java
│   │   ├── ConexionSQLite.java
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
│   │   └── Pago.java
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

## Contexto previo

Este proyecto ha sido modificado para arreglar algunos problemas de estructura y planteamiento. Permanecen dos clases de gestión de archivos CSV y JSON que no se usan, pero se deben mantener para futura compatibilidad (el programa debe poder cambiarse a cualquiera de estos archivos si se necesita o se desea).
