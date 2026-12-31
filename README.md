# GestorGuardias

Aplicación Android para gestionar las guardias semanales (nocturna y matutina) de una oficina con múltiples departamentos. Diseñada para un dispositivo compartido (tablet de oficina) con modo consulta y modo administrador protegido por PIN.

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Material%203-556B2F)
![Database](https://img.shields.io/badge/Database-Room-4CAF50)
![License](https://img.shields.io/badge/License-MIT-blue)

---

## Capturas de pantalla

### Pantalla principal (modo consulta)

| Modo consulta | Selector de departamento | Contacto por llamada/WhatsApp |
|:---:|:---:|:---:|
| ![Principal](docs/screenshots/main_consulta.png) | ![Selector](docs/screenshots/main_selector.png) | ![Contacto](docs/screenshots/main_contacto.png) |

### Modo administrador (PIN)

| Diálogo de PIN | Menú de administrador | Cambiar PIN |
|:---:|:---:|:---:|
| ![PIN](docs/screenshots/admin_pin.png) | ![Menú admin](docs/screenshots/admin_menu.png) | ![Cambiar PIN](docs/screenshots/admin_cambiar_pin.png) |

### Gestión de personas

| Lista de personas | Agregar/editar persona |
|:---:|:---:|
| ![Personas](docs/screenshots/personas_lista.png) | ![Editar persona](docs/screenshots/personas_editar.png) |

### Gestión de semanas

| Lista de semanas | Editar semana |
|:---:|:---:|
| ![Semanas](docs/screenshots/semanas_lista.png) | ![Editar semana](docs/screenshots/semanas_editar.png) |

### Gestión de departamentos

| Lista de departamentos | Agregar/editar departamento |
|:---:|:---:|
| ![Departamentos](docs/screenshots/departamentos_lista.png) | ![Editar departamento](docs/screenshots/departamentos_editar.png) |

### Historial de cambios

![Historial](docs/screenshots/historial.png)

---

## Características

- **Consulta pública**: muestra la guardia en curso y las próximas 8 semanas, filtradas por departamento.
- **Selector de fecha**: consulta guardias pasadas o futuras sin cambiar la fecha del dispositivo.
- **Contacto directo**: botones de llamada y WhatsApp al guardia nocturno y matutino (si tiene teléfono).
- **Modo administrador con PIN**: acceso a la gestión de personas, semanas, departamentos, importación/exportación y historial.
- **Seguridad del PIN**: el cambio de PIN requiere ingresar el PIN actual y el nuevo. No se puede cambiar desde el diálogo de entrada.
- **CRUD de personas**: nombre, teléfono y departamento (opcional).
- **CRUD de semanas**: fechas de inicio/fin, persona nocturna, persona matutina, departamento obligatorio. Validación de solapamiento dentro del mismo departamento.
- **CRUD de departamentos**: dinámicos; no se puede eliminar un departamento con semanas o personas asignadas.
- **Importación/Exportación de Excel**: lee y escribe el formato original (`Fechas | Guardia nocturna | Guardia matutina`) más una hoja "Personas" con `Nombre | Departamento | Teléfono`.
- **Historial de cambios**: registra cada operación (crear, editar, eliminar, importar, exportar, cambiar PIN) con fecha/hora.
- **Notificaciones diarias**: aviso de cambio de guardia mediante WorkManager.
- **Multi-año**: las fechas reales son la fuente de verdad; el año sale de ahí.
- **Splash screen** con fondo verde olivo y diseño Material3.

---

## Stack técnico

| Componente | Tecnología |
|---|---|
| Lenguaje | Kotlin |
| UI | XML + ViewBinding + Material3 |
| Persistencia | Room (SQLite) con migraciones 1→2 y 2→3 |
| Excel | `fastexcel-reader` (lectura) + `fastexcel` (escritura) |
| Notificaciones | WorkManager |
| Corrutinas | `kotlinx-coroutines-android` |
| Seguridad local | SHA-256 para el PIN en `SharedPreferences` |

### Paleta de colores

- Verde olivo principal: `#556B2F` (`olive_700`)
- Verde olivo suave: `#6B8E23` (`olive_500`)
- Fondo claro: `#EEF2E2` (`olive_50`)
- Blanco hueso: `#F9F6F0` (`bone_white`)
- Blanco hueso secundario: `#F2EEE6` (`bone_white_2`)

---

## Requisitos

- Android Studio (versión reciente con soporte para AGP 9+)
- JDK 11 (el que trae Android Studio JBR)
- SDK mínimo: **API 26 (Android 8.0)**
- Dispositivo o emulador con Android 8.0+

---

## Instalación y compilación

### 1. Clonar el repositorio

```bash
git clone https://github.com/<tu-usuario>/GestorGuardias.git
cd GestorGuardias
```

### 2. Configurar el keystore para firmar el release

El repositorio **no incluye** el keystore ni las contraseñas. Para compilar el APK de release, crea un archivo `keystore.properties` en la raíz del proyecto con:

```properties
storeFile=C:/ruta/a/tu/keystore.jks
storePassword=TU_CONTRASEÑA
keyAlias=tu_alias
keyPassword=TU_CONTRASEÑA_CLAVE
```

Y coloca tu archivo `.jks` en la ruta indicada. Ambos archivos (`keystore.properties` y `*.jks`) están ignorados por `.gitignore`.

### 3. Compilar en Android Studio

- Abre el proyecto.
- `Build → Clean Project` y `Build → Rebuild Project`.
- `Run ▶️` para instalar en un emulador o dispositivo conectado.

### 4. Compilar desde línea de comandos

Debug:

```bash
./gradlew assembleDebug
```

Release (requiere `keystore.properties`):

```bash
./gradlew assembleRelease --no-configuration-cache -x lintVitalRelease
```

El APK se genera en `app/build/outputs/apk/release/app-release.apk`.

---

## Formato del Excel

### Hoja 1: `Hoja1`

| Fechas | Guardia nocturna | Guardia matutina |
|---|---|---|
| 4–10 enero | Nombre Completo | Nombre Completo |
| 11–17 enero | Nombre Completo | Nombre Completo |
| ... | ... | ... |

Formatos de fecha soportados: `4–10 enero`, `29 marzo–4 abril`, `27 diciembre–2 enero 2028`.

### Hoja 2: `Personas`

| Nombre | Departamento | Teléfono |
|---|---|---|
| Nombre Completo | Sistemas | 999445**** |
| ... | ... | ... |

- La hoja "Personas" es opcional: si no existe, las personas se crean sin departamento ni teléfono y las semanas se asignan al departamento "General".
- Si la Hoja1 incluye una columna D con departamento, esa semana usará ese departamento en lugar de "General".

---

## Modelo de datos

- **Persona**: `id`, `nombre` (único), `activo`, `telefono` (opcional), `departamentoId` (opcional).
- **Semana**: `id`, `fechaInicio`, `fechaFin`, `guardiaNocturnaId`, `guardiaMatutinaId`, `departamentoId` (obligatorio).
- **Departamento**: `id`, `nombre` (único).
- **Historial**: `id`, `fechaHora`, `accion`, `entidad`, `detalle`.

Restricciones:
- No se puede eliminar una persona con semanas asignadas (se desactiva).
- No se puede eliminar un departamento con semanas o personas asignadas.
- No puede haber dos semanas solapadas dentro del mismo departamento.
- La misma persona no puede ser nocturna y matutina en la misma semana.

---

## Flujo de uso

1. **Primer arranque**: la app importa el Excel de `assets/guardias_2027.xlsx` y crea las semanas en el departamento "General".
2. **Consulta**: el usuario ve la guardia actual y las próximas semanas del departamento seleccionado.
3. **Contacto**: si el guardia tiene teléfono, aparecen los botones de llamada y WhatsApp.
4. **Admin**: pulsa el candado, ingresa el PIN (inicial `0000`), accede a la gestión.
5. **Importar**: desde el botón de importar en modo admin, selecciona un `.xlsx` con la hoja "Personas" y la hoja de semanas.
6. **Exportar**: genera un `.xlsx` con dos hojas, listo para compartir o respaldar.

---

## Seguridad

- El PIN del administrador se guarda **hasheado con SHA-256** en `SharedPreferences`. No se almacena en texto plano.
- El cambio de PIN requiere ingresar el PIN actual y el nuevo; no se puede hacer desde el diálogo de entrada.
- El keystore de firma y las contraseñas están fuera del repositorio (`keystore.properties` y `*.jks` en `.gitignore`).
- La app no tiene backend ni sincronización remota: cada dispositivo mantiene su propia base de datos local.

---

## Licencia

Este proyecto está bajo la licencia MIT. Ver [LICENSE](LICENSE) para más detalles.

---

## Autor

- **<German Quen>** — Desarrollo inicial
- Repositorio: [github.com/QUEN97/GestorGuardias](https://github.com/QUEN97/GestorGuardias)