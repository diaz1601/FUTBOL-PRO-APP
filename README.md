# FOOTBALL PLAYER

Aplicación Android para futbolistas, con interfaz oscura y herramientas para organizar el entrenamiento y seguir la actividad.

## Funciones disponibles

- **Entrenamiento:** creación de rutinas personalizadas por lugar, objetivos y duración; guardado local y sincronización con la cuenta cuando hay conexión.
- **Mis rutinas:** consulta y seguimiento del progreso de las rutinas guardadas.
- **Progreso:** calendario de actividad, días entrenados, rachas, metas semanales y estimaciones orientativas.
- **IA del Jugador:** chat de asistencia y orientación de entrenamiento sujeto a disponibilidad de conexión y cuota.
- **Perfil y CV:** datos deportivos editables, guardado local y sincronización; exportación y opción de compartir el CV en PDF o texto.
- **Nutrición y hábitos:** registro de comidas, hidratación y hábitos.
- **Centro PRO:** herramientas adicionales, incluido GPS con distancia, contador de pasos cuando el dispositivo lo permite e historial local de sesiones.
- **Notificaciones:** configuración del recordatorio diario y su hora desde Configuración.
- **Biblioteca de vídeo:** selección y almacenamiento de vídeos para consulta y gestión de análisis guardados.

## Límites que deben tenerse en cuenta

- Las métricas de progreso son estimaciones basadas en los registros de la app; no son mediciones profesionales del rendimiento.
- El GPS y el contador de pasos dependen de los permisos, sensores y condiciones del dispositivo. El seguimiento GPS se detiene al salir de su pantalla.
- La carga o el registro de vídeos no significa que exista análisis automático de vídeo con IA. Esa función requiere un motor de visión por computadora y no debe considerarse disponible hasta que se implemente y pruebe.
- Los registros locales pueden seguir disponibles sin conexión, pero la sincronización con la cuenta necesita internet.
- En un dispositivo compartido, los datos locales se mantienen separados por cuenta al cambiar de usuario.
- La información de nutrición es general y no sustituye una valoración profesional.
- Los APK de depuración generados por GitHub Actions son para pruebas. No equivalen a una versión firmada y preparada para publicación en Google Play.

## Desarrollo y compilación

- Rama de trabajo actual: `futbol-pro-v2`.
- Repositorio: [diaz1601/FUTBOL-PRO-APP](https://github.com/diaz1601/FUTBOL-PRO-APP).
- Las compilaciones de prueba se generan mediante GitHub Actions. Descarga el artefacto APK de una ejecución completada correctamente.
- Antes de considerar una versión final, hay que instalarla y probar en un dispositivo Android las funciones que dependen de permisos, sensores, notificaciones, almacenamiento y uso compartido.
