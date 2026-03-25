## 🚀 Instrucciones para ejecutar la app

Para poder ejecutar correctamente la aplicación, es necesario configurar una clave de API de Google Maps y habilitar ciertos servicios en Google Cloud Console.

### 1. Crear o editar el archivo `local.properties`

En la raíz del proyecto, crea (o abre) el archivo:

```
local.properties
```

Agrega la siguiente línea con tu clave de API:

```
MAPS_API_KEY=TU_API_KEY_AQUI
```

---

### 2. Configurar Google Cloud Console

Debes generar una API Key y habilitar los siguientes servicios en tu proyecto de Google Cloud:

* **Routes API**
* **Maps SDK for Android**
* **Places API (New)**

Pasos:

1. Ve a Google Cloud Console
2. Crea un proyecto (o usa uno existente)
3. Habilita los servicios mencionados
4. Ve a la sección de credenciales
5. Genera una **API Key**
6. Copia la clave y colócala en el archivo `local.properties`

---

### 3. Sincronizar y ejecutar

Una vez configurado todo:

1. Abre el proyecto en Android Studio
2. Sincroniza Gradle
3. Ejecuta la aplicación en un emulador o dispositivo físico

---

## 🏗️ Arquitectura de la aplicación

La aplicación sigue una arquitectura moderna basada en **Clean Architecture** combinada con el patrón **MVVM (Model-View-ViewModel)**, lo que permite una clara separación de responsabilidades, alta mantenibilidad y facilidad para testing.

---

### 🧩 Enfoque general

* **Clean Architecture** divide la app en capas independientes (data, domain, presentation).
* **MVVM** organiza la capa de presentación separando la UI de la lógica de estado.

Esto permite que:

* La lógica de negocio sea independiente de frameworks.
* La UI sea reactiva y fácil de mantener.
* Los cambios en una capa no afecten directamente a las demás.

---

### 📂 Estructura de carpetas

#### 🔹 `data`

Contiene la implementación de acceso a datos.

* Repositorios (implementaciones concretas)
* DataSources (locales y remotos)
* Integración con:

    * **Room** → persistencia local
    * **Retrofit + OkHttp** → consumo de APIs

---

#### 🔹 `domain`

Contiene la lógica de negocio pura.

* Casos de uso (UseCases)
* Modelos de dominio
* Reglas de negocio
* Errores tipados

> ⚠️ Esta capa no depende de ninguna otra (ni Android, ni frameworks).

---

#### 🔹 `presentation`

Encargada de la UI.

* Screens (Compose)
* ViewModels (estado y lógica de UI)
* Componentes reutilizables
* Theme y estilos

Se aplica **UDF (Unidirectional Data Flow)**:

* La UI observa el estado
* El ViewModel maneja eventos y actualiza el estado

---

#### 🔹 `navigation`

Contiene toda la lógica de navegación de la app:

* Definición de rutas
* NavGraph
* Paso de argumentos entre pantallas
* Manejo de resultados entre screens

---

#### 🔹 `di`

Configuración de inyección de dependencias usando **Hilt**.

* Módulos de dependencias
* Provisión de:

    * Repositorios
    * UseCases
    * Clientes de red
    * Base de datos

---

### 🔌 Tecnologías utilizadas

* **Room** → almacenamiento local de citas
* **Retrofit + OkHttp** → comunicación con APIs (Google Maps, Places, Routes)
* **Hilt** → inyección de dependencias
* **Jetpack Compose** → UI declarativa
* **Coroutines + Flow** → manejo de estado y asincronía

---

## ⚙️ Integración Continua (CI)

Este proyecto utiliza **GitHub Actions** para automatizar el proceso de build y verificación de calidad del código en cada cambio.

### 🔄 Flujo de CI

El pipeline se ejecuta automáticamente cuando:

* Se hace push a la rama `main`
* Se abre o actualiza un Pull Request hacia `main`

### 🛠️ Tareas ejecutadas

El workflow realiza las siguientes acciones:

1. **Checkout del código**
2. **Configuración de JDK 17**
3. **Cache de dependencias de Gradle** (mejora tiempos de ejecución)
4. **Build del proyecto**
5. **Análisis estático con Lint**

### 📄 Archivo de configuración

El pipeline está definido en:

```
.github/workflows/android-ci.yml
```

### 🚀 Comandos ejecutados

```bash
./gradlew assembleDebug
./gradlew lintDebug
```
