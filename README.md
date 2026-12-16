# 🏋️ Gestión de Gimnasio — Patrón DAO, Transacciones y Savepoints en JDBC

Proyecto práctico de **Acceso a Datos (2.º DAM — UD2: Bases de datos relacionales)** desarrollado en Java con **JDBC** y **MySQL 8**. Implementa el patrón de diseño **DAO (Data Access Object)** con tipos genéricos para gestionar los socios, actividades, inscripciones, recibos y taquillas de un gimnasio.

> 📄 **Contexto del ejercicio:** En este repositorio se adjunta el documento PDF con el enunciado completo, el diagrama UML de clases, el modelo relacional y los resultados esperados tras la ejecución.

---

## 🏗️ Arquitectura y Estructura del Proyecto

El código sigue una arquitectura desacoplada donde la clase principal (`App`) interactúa exclusivamente a través de la interfaz `SocioDAO`, aislando toda la lógica SQL y el manejo de conexiones en la implementación `SocioDAOMySQL`.

```text
├── gimnasio_dao.sql                         # Script DDL/DML con tablas, datos iniciales y procedimientos
├── db.properties.example                    # Plantilla de configuración de conexión
├── pom.xml                                  # Dependencias Maven (MySQL Connector/J)
└── src/main/java/gimnasio/
    ├── App.java                             # Batería de pruebas funcionales sobre SocioDAO
    ├── dao/
    │   ├── DAO.java                         # Interfaz genérica CRUD<T, K>
    │   ├── SocioDAO.java                    # Interfaz específica del dominio Socio
    │   └── SocioDAOMySQL.java               # Implementación JDBC completa
    ├── modelo/
    │   ├── Socio.java                       # Entidad de dominio (POJO)
    │   └── ResultadoRecarga.java            # Record inmutable para salida de procedimiento almacenado
    └── util/
        ├── ConexionBD.java                  # Factoría de conexiones desde db.properties
        └── Visor.java                       # Utilidad de inspección de tablas en consola
```

---

## 🧠 Solución Técnica por Apartados

### 1.1 y 1.2 · Interfaces Genéricas y Operaciones CRUD
* **Diseño genérico:** `DAO<T, K>` define el contrato base (`insertar`, `actualizar`, `eliminar`, `buscarPorId`, `listarTodos`) y `SocioDAO` lo extiende añadiendo las operaciones de negocio.
* **Claves autogeneradas:** En `insertar`, se utiliza `Statement.RETURN_GENERATED_KEYS` junto con `getGeneratedKeys()` para recuperar el `id` asignado por MySQL e hidratar el objeto `Socio` en memoria.
* **Control de existencia y mapeo:** `actualizar` y `eliminar` verifican que `executeUpdate() == 1`, lanzando una `SQLException("El socio X no existe")` si no hay filas afectadas. `buscarPorId` retorna un `Optional<Socio>` y `listarTodos` ordena explícitamente mediante `ORDER BY id`, reutilizando el método auxiliar privado `mapear(ResultSet)`.

### 1.3 · Inserción Masiva Atómica (`insertarListado`)
* **Ejecución por lotes (*Batch*) + Transacción:** Se desactiva el modo automático (`con.setAutoCommit(false)`), se añaden todos los socios al lote mediante `addBatch()` y se envían en bloque con `executeBatch()`.
* **Propiedad "Todo o Nada":** Si algún registro viola una restricción (por ejemplo, un `dni` duplicado), el bloque `catch` ejecuta `con.rollback()`, garantizando que no se persista ningún socio de la lista, y el bloque `finally` restaura `setAutoCommit(true)`.

### 1.4 · Baja Individual con Integridad Referencial (`darDeBaja`)
* **Operación atómica en dos pasos:** Dentro de una transacción manual, primero se traslada el registro a la tabla histórica mediante `INSERT INTO socio_baja ... SELECT ... FROM socio` (conservando su `id` original y añadiendo `fecha_baja` y `motivo`) y posteriormente se elimina de `socio`.
* **Protección por claves foráneas:** Si el socio no existe (`executeUpdate() != 1`) o tiene inscripciones/taquilla asociadas (MySQL lanza `SQLException` por restricción de clave ajena), se ejecuta `con.rollback()` deshaciendo la copia en `socio_baja`.

### 1.5 · Baja por Lotes Tolerante a Fallos (`darDeBajaListado`)
* **Sub-transacciones con `Savepoint`:** Para evitar que el fallo de un socio aborte el procesamiento del resto de la lista, antes de procesar cada identificador del bucle se crea un punto de guardado (`Savepoint sv = con.setSavepoint()`).
* **Contención de errores:** Cada iteración cuenta con su propio bloque `try-catch`. Si falla la copia o el borrado de un socio concreto, se invoca `con.rollback(sv)` (deshaciendo únicamente los cambios de esa iteración), se añade su `id` a la lista de fallidos y el bucle continúa. Al finalizar el recorrido, un único `con.commit()` confirma todas las bajas exitosas.

### 1.6 · Inscripción con Pago y Doble Nivel de `Savepoint` (`inscribirConPago`)
Este método coordina tres fases dentro de una única transacción utilizando **dos puntos de guardado anidados**:

1. **Fase 1 — Inscripción obligatoria:** Se valida la existencia de la actividad y disponibilidad de plazas (`plazas_libres > 0`), se inserta la inscripción como `PENDIENTE_PAGO` y se descuenta una plaza. Cualquier fallo aquí (incluida inscripción duplicada por clave primaria compuesta) escala al `catch` principal ejecutando un `rollback()` total. Tras superar esta fase se marca **`svCuota`**.
2. **Fase 2 — Cobro de cuota:** Se descuenta la cuota del saldo del socio (protegido por `CHECK (saldo >= 0)`), se emite el recibo `'CUOTA'` y se actualiza la inscripción a `'PAGADA'`. Si el saldo es insuficiente, se revierte hasta **`svCuota`**, manteniendo la inscripción como `PENDIENTE_PAGO`. Tras cobrar la cuota se marca **`svTaquilla`**.
3. **Fase 3 — Asignación de taquilla (si `conTaquilla || requiereTaquilla`):** Se busca la taquilla libre con número más bajo (`ORDER BY numero ASC LIMIT 1`), se asigna al socio (protegida por restricción `UNIQUE`), se cobran `5,00 €` y se genera el recibo `'TAQUILLA'`. Ante cualquier fallo en esta fase:
   * Si la actividad **no exige** taquilla (`!requiereTaquilla`), se revierte solo hasta **`svTaquilla`**, conservando la inscripción como `PAGADA sin taquilla`.
   * Si la actividad **exige** taquilla (`requiereTaquilla`), se relanza la excepción hacia el nivel superior para revertir hasta **`svCuota`**, dejando la inscripción como `PENDIENTE_PAGO`.

### 1.7 y 1.8 · Procedimientos Almacenados con `CallableStatement`
* **`sociosDeActividad` (`{call socios_de_actividad(?)}`):** Invoca un procedimiento con parámetro de entrada (`IN`) que finaliza con una consulta `SELECT`. Se ejecuta mediante `executeQuery()` y se transforma el `ResultSet` resultante reutilizando `mapear(rs)`.
* **`recargarSaldo` (`{call recargar_saldo(?,?,?)}`):** Gestiona parámetros mixtos: `IN` para el `idSocio`, `INOUT` para el importe solicitado/abonado (configurado tanto con `setBigDecimal` como con `registerOutParameter`) y `OUT` para el saldo final. Tras ejecutar `cs.execute()`, se extraen ambos valores con `getBigDecimal` (preservando el `null` SQL cuando el socio no existe) para construir el *record* `ResultadoRecarga`.

---

## ⚙️ Requisitos y Puesta en Marcha

1. **Requisitos previos:** Java 17+, Maven y MySQL 8.0+.
2. **Inicializar la base de datos:** Ejecuta el script `gimnasio_dao.sql` en tu servidor MySQL para crear el esquema `gimnasio_dao`, los datos iniciales y los procedimientos almacenados.
3. **Configurar la conexión:** Copia `db.properties.example` como `db.properties` en la raíz del proyecto y ajusta tus credenciales:
   ```properties
   db.url=jdbc:mysql://localhost:3306/gimnasio_dao
   db.user=root
   db.password=tu_contraseña
   ```
4. **Ejecutar:** Compila y lanza la clase `gimnasio.App` para verificar la batería completa de pruebas y el estado final de las tablas.