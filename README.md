\# 🔐 MobileSecureApp



Aplicación móvil Android desarrollada en \*\*Kotlin\*\* para la captura, almacenamiento y gestión segura de evidencias digitales.



El proyecto integra diferentes mecanismos de seguridad y recopilación de información del dispositivo, incluyendo \*\*autenticación, biometría, ubicación GPS, sensores, cámara, análisis de metadatos EXIF, cifrado, hashes, firmas digitales y validación de integridad\*\*.



\---



\## 📱 Descripción



\*\*MobileSecureApp\*\* permite generar evidencias digitales asociadas a información contextual del dispositivo.



Cada evidencia puede contener:



\* 📷 Imagen capturada mediante la cámara.

\* 📍 Ubicación geográfica.

\* 📱 Información del dispositivo.

\* 📊 Datos del acelerómetro.

\* 🕐 Fecha y hora de captura.

\* 🖼️ Metadatos EXIF de la imagen.

\* 🔐 Información de seguridad.

\* 🔒 Estado de cifrado.

\* #️⃣ Hash criptográfico.

\* ✍️ Firma digital.

\* ✅ Validación de integridad.



La aplicación está diseñada considerando principios de \*\*seguridad, integridad y trazabilidad de la información\*\*.



\---



\## 🛡️ Características principales



\### 🔑 Autenticación



La aplicación cuenta con un flujo de autenticación para controlar el acceso a las funcionalidades protegidas.



\### 👆 Autenticación biométrica



Se utiliza autenticación biométrica como mecanismo adicional de seguridad para proteger determinadas operaciones.



\### 📷 Captura de evidencia



La aplicación permite utilizar la cámara del dispositivo para generar una evidencia fotográfica.



\### 📍 Ubicación GPS



Durante la generación de una evidencia se puede recopilar información de ubicación mediante las coordenadas geográficas del dispositivo.



\### 📊 Sensores



Se recopilan datos del acelerómetro, incluyendo:



\* Eje X.

\* Eje Y.

\* Eje Z.

\* Magnitud.

\* Estado.

\* Máxima aceleración.

\* Número de muestras.



\### 🖼️ Metadatos EXIF



Las imágenes son analizadas para obtener información disponible en sus metadatos EXIF, como:



\* Fabricante.

\* Modelo.

\* Fecha y hora original.

\* Exposición.

\* Apertura.

\* ISO.

\* Distancia focal.

\* Coordenadas GPS EXIF.

\* Resolución.



\### 🔐 Protección de evidencias



Las evidencias utilizan mecanismos criptográficos para proteger su información e identificar modificaciones.



Entre los mecanismos implementados se encuentran:



\* Cifrado de imágenes.

\* SHA-256.

\* Hash de evidencia.

\* Firma digital RSA.

\* Android Keystore.

\* Verificación de integridad.



\---



\## 🏗️ Arquitectura general



El proyecto está organizado utilizando una separación por responsabilidades.



```text

MobileSecureApp

│

├── data

│   ├── model

│   └── repository

│

├── ui

│   ├── auth

│   ├── evidence

│   └── ...

│

├── utils

│   ├── EncryptionUtils

│   ├── EvidenceSecurityHelper

│   ├── EvidenceStorage

│   ├── IntegrityUtils

│   └── ...

│

└── res

&#x20;   ├── layout

&#x20;   ├── drawable

&#x20;   ├── values

&#x20;   └── ...

```



\---



\## 🔄 Flujo de una evidencia



El flujo general de generación de una evidencia es:



```text

Autenticación

&#x20;    ↓

Validación de acceso

&#x20;    ↓

Captura mediante cámara

&#x20;    ↓

Obtención de ubicación

&#x20;    ↓

Lectura de sensores

&#x20;    ↓

Análisis de metadatos EXIF

&#x20;    ↓

Generación de hash

&#x20;    ↓

Cifrado de información

&#x20;    ↓

Firma digital

&#x20;    ↓

Almacenamiento / sincronización

&#x20;    ↓

Validación de integridad

&#x20;    ↓

Consulta de evidencia

```



\---



\# 📸 Evidencias de funcionamiento



Las siguientes capturas documentan el funcionamiento de las principales características implementadas en la aplicación.



\## 1. Login y autenticación



Pantalla inicial de autenticación de MobileSecureApp.



!\[Login](docs/evidencias/01-login.png)



\---



\## 2. Autenticación biométrica



Demostración del mecanismo de autenticación biométrica utilizado para proteger el acceso.



!\[Autenticación biométrica](docs/evidencias/02-biometria.png)



\---



\## 3. Dashboard - user



Pantalla principal de la aplicación después de completar la autenticación.



!\[Dashboard](docs/evidencias/03-dashboard.png)

\## 3.1 Dashboard - admin



!\[Dashboard](docs/evidencias/03_1-dashboard.png)

\---



\## 4. Captura de evidencia



Captura de una evidencia utilizando la cámara del dispositivo.



!\[Captura de evidencia](docs/evidencias/04-captura-evidencia.png)



\---



\## 5. Detalle de evidencia - user



Vista detallada de una evidencia con sus diferentes categorías de información separadas:


\* Ubicación.

\* Información del dispositivo.

\* Datos del sensor.

\* Metadatos EXIF.

\* Seguridad.



!\[Detalle de evidencia](docs/evidencias/05-detalle-evidencia.png)



\## 6. Detalle de evidencia - admin



Vista detallada de una evidencia con sus diferentes categorías de información separadas:



\* Ubicación.

\* Información del dispositivo.

\* Datos del sensor.

\* Metadatos EXIF.

\* Seguridad.



!\[Detalle de evidencia](docs/evidencias/06-detalle-evidencia-admin.png)



\## 7. Panel adminstración - admin



Pantalla de Panel de administración:



\* Ubicación.

\* Información del dispositivo.

\* Datos del sensor.

\* Metadatos EXIF.

\* Seguridad.



!\[Detalle de evidencia](docs/evidencias/07-panel-admin.png)


\---



\# 🌿 Control de versiones



El desarrollo de MobileSecureApp se realizó utilizando \*\*Git\*\*, empleando ramas independientes para organizar las diferentes funcionalidades.



\## Ramas utilizadas



| Rama                     | Propósito                                     |

| ------------------------ | --------------------------------------------- |

| `main`                   | Integración final del proyecto                |

| `feature/authentication` | Desarrollo de autenticación                   |

| `feature/evidence`       | Desarrollo de captura y gestión de evidencias |

| `feature/security`       | Implementación de mecanismos de seguridad     |

| `feature/validation`     | Validación de integridad de evidencias        |



\## Historial de desarrollo



El proyecto fue desarrollado progresivamente mediante commits y ramas independientes, posteriormente integradas mediante merges hacia `main`.



Historial representativo:



```text

82a1afb  chore: establish Android project foundation

&#x20;   │

&#x20;   ├── feature/authentication

&#x20;   │       └── 4491ce8  fix: improve authentication login flow

&#x20;   │

&#x20;   ├── feature/evidence

&#x20;   │       ├── 032c534  feat: improve evidence list performance

&#x20;   │       ├── 8121e2b  refactor: organize evidence list diff calculation

&#x20;   │       └── 0bff8d0  feat: complete evidence detail view

&#x20;   │

&#x20;   ├── feature/security

&#x20;   │       ├── 359c3f3  security: enforce cryptographic evidence signatures

&#x20;   │       ├── 3bb52ab  security: reject unsigned evidence

&#x20;   │       ├── cc90b59  security: enforce end-to-end evidence integrity

&#x20;   │       └── d583649  fix: harden evidence encryption and integrity validation

&#x20;   │

&#x20;   └── feature/validation

&#x20;           └── d8d7891  feat: strengthen evidence integrity validation

```



Las funcionalidades fueron integradas progresivamente en `main` mediante commits de merge.



\---



\# 🧪 Verificación del proyecto



Antes de la integración final se realizaron pruebas de compilación y ejecución de pruebas automatizadas.



Comandos utilizados:



```bash

./gradlew.bat clean

./gradlew.bat test

./gradlew.bat assembleDebug

```



Resultado:



```text

BUILD SUCCESSFUL

```



El proyecto final se encuentra integrado en `main` con el árbol de trabajo limpio.



\---



\# 📂 Documentación visual



Las evidencias visuales del funcionamiento de la aplicación se encuentran en:



```text

docs/evidencias/

```



Estas capturas permiten relacionar las funcionalidades implementadas con su funcionamiento observable dentro de la aplicación.



\---



\# 👨‍💻 Tecnologías



\* \*\*Kotlin\*\*

\* \*\*Android\*\*

\* \*\*Android Studio\*\*

\* \*\*Firebase\*\*

\* \*\*Cloud Firestore\*\*

\* \*\*CameraX\*\*

\* \*\*Android Keystore\*\*

\* \*\*SHA-256\*\*

\* \*\*RSA\*\*

\* \*\*EXIF\*\*

\* \*\*GPS / Location\*\*

\* \*\*Accelerometer\*\*

\* \*\*Git / GitHub\*\*



\---



\# 🔒 Seguridad



MobileSecureApp incorpora diferentes capas de protección para las evidencias digitales:



```text

Autenticación

&#x20;     +

Biometría

&#x20;     +

Cifrado

&#x20;     +

SHA-256

&#x20;     +

Firma RSA

&#x20;     +

Android Keystore

&#x20;     +

Validación de integridad

```



El objetivo es proporcionar mecanismos que permitan proteger la confidencialidad e integridad de las evidencias generadas por la aplicación.



\---



\# 📌 Estado del proyecto



\*\*Estado:\*\* Integrado y funcional.



\*\*Rama principal:\*\* `main`



\*\*Control de versiones:\*\* Git + GitHub



\*\*Organización del desarrollo:\*\* ramas por funcionalidad y merges hacia `main`.



\---



\## 📄 Nota



Este repositorio corresponde al proyecto académico \*\*MobileSecureApp\*\*, desarrollado como aplicación móvil Android enfocada en la captura y protección de evidencias digitales.



