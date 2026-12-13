# Alerta de bordos (APK)

Registra bordos/topes con el GPS y te avisa con voz, pitido y vibración antes de llegar.

## Opción A: Android Studio
1. Abre esta carpeta con Android Studio (File > Open).
2. Espera a que sincronice Gradle.
3. Build > Build APK(s). El APK queda en `app/build/outputs/apk/`.

## Opción B: GitHub Actions (sin instalar nada)
1. Crea un repo nuevo en GitHub y sube todo el contenido de esta carpeta.
2. Ve a la pestaña **Actions** > "Compilar APK" (corre solo al hacer push).
3. Al terminar, descarga **AlertaBordos-apk** en la sección Artifacts, descomprime e instala el .apk en tu teléfono.

## Uso
- Toca **Iniciar** y deja la app abierta (la pantalla se queda encendida).
- Al pasar por un bordo, toca **Registrar bordo aquí** (mejor que lo haga el copiloto).
- Ajusta a cuántos metros quieres el aviso y la velocidad mínima.
- La interfaz está en `app/src/main/assets/index.html`.
