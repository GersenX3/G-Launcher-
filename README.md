# G-Launcher

Launcher minimalista y retro para Android: solo texto, fuentes pixel y unos cuantos widgets útiles.
Hecho con Kotlin + Jetpack Compose.

## Qué hace

- **Idioma:** la primera vez que lo abres te pide elegir Español o English. Se cambia en Ajustes > IDIOMA.
- **Inicio:** reloj (tócalo para abrir las alarmas), fecha, recuadro con pestañas y hasta 20 apps favoritas
  (si no caben, la lista se desplaza). Mantén presionada una app para abrir su menú.
- **Pestañas del inicio:** HOY (tiempo de pantalla y pasos), HÁBITOS, PENDIENTES y AGENDA.
  Toca una pestaña o desliza a los lados dentro del recuadro para cambiar. Se recuerda la última abierta.
  Cada pestaña aparece solo si su función está encendida en Ajustes > PESTAÑAS DEL INICIO.
- **Diseño del recuadro** (Ajustes > DISEÑO DEL RECUADRO): pestañas una a la vez, 2 paneles arriba
  y abajo, 2 paneles lado a lado, cuadrícula de 4 o todas en lista. En los paneles toca `<` `>` o
  desliza de lado para elegir qué muestra cada uno; la elección se guarda.
- **Gestos:** desliza hacia arriba para abrir las apps y hacia abajo para ver las notificaciones.
- **Apps:** lista A-Z con buscador. Ignora acentos y con "Ir" abre la primera coincidencia.
  Al escribir aparecen botones para buscar ese texto en Google, Play Store y las apps que
  acepten búsquedas (YouTube, Spotify...); se eligen en Ajustes > BUSCAR EN.
  Mantén presionada una app para ponerla en el inicio, moverla, renombrarla, ocultarla,
  ver su info o desinstalarla.
- **Tamaño del texto:** barra en Ajustes (70 % a 150 %) que cambia todo el launcher.
- **Widgets:** tiempo de pantalla de hoy, pasos, hábitos del día y
  próximos eventos del calendario (hoy y mañana). Cada uno se enciende o apaga en Ajustes.
- **Pendientes:** escribe en la pestaña del inicio y toca un pendiente para marcarlo. En su
  pantalla ("ver todo >") mantén presionado para borrar o usa BORRAR HECHOS. Los hechos se borran solos a los 7 días.
- **Hábitos:** se marcan con un toque desde el widget del inicio. En su pantalla muestra los últimos 7 días y tu racha. Toca el nombre para marcar hoy, toca un día
  para corregirlo y mantén presionado el nombre para borrar el hábito.
- **Temas:** Teclado naranja, Monitor verde, Reloj nocturno, Terminal ámbar, Papel y Blanco y negro.
- **Ajustes:** reloj de 24 h, ocultar la barra de estado, reordenar favoritas, apps ocultas y permisos.

## Compilar con GitHub Actions

1. Crea un repo vacío en GitHub (por ejemplo `G-Launcher`).
2. Sube el proyecto:
   ```bash
   cd G-Launcher
   git init -b main
   git add .
   git commit -m "G-Launcher 0.1"
   git remote add origin https://github.com/GersenX3/G-Launcher.git
   git push -u origin main
   ```
3. Abre la pestaña **Actions** del repo. Cuando termine "Build APK" (unos 5 minutos), descarga
   **G-Launcher-apk** en la sección *Artifacts*. Es un .zip que trae el APK.
4. Instálalo en el teléfono y elígelo como app de inicio: Ajustes > AJUSTES > ELEGIR APP DE INICIO.

El repo incluye un `debug.keystore` fijo. Así todos los APK salen con la misma firma y puedes
actualizar sin desinstalar ni perder tus datos. Es solo para uso personal: para publicar en
Play Store haz tu propia llave de release.

## Compilar en Android Studio

Abre la carpeta del proyecto, espera a que Gradle sincronice y dale a ▶ Run.

## Permisos

Todos son opcionales. Si no das alguno, su widget muestra "permitir >" y lo puedes tocar para activarlo.

| Widget | Permiso |
|---|---|
| Tiempo de pantalla | Acceso a datos de uso (acceso especial) |
| Pasos | Actividad física |
| Calendario | Calendario |

La app no usa internet y no manda datos a ningún lado.

## Notas

- Los pasos se toman del sensor del teléfono. Los que des entre la medianoche y la primera vez
  que abras el inicio ese día se cuentan para el día anterior.
- Deslizar hacia abajo para ver las notificaciones usa una función oculta de Android. En algunos
  teléfonos no funciona.

## Estructura

```
app/src/main/java/com/gersenx3/glauncher/
├── MainActivity.kt          Actividad única, tema y barras del sistema
├── LauncherViewModel.kt     Estado y acciones de todo el launcher
├── i18n/Strings.kt          Textos en español e inglés (agrega idiomas aquí)
├── data/                    Preferencias, lista de apps, hábitos y pendientes
├── widgets/                 Tiempo de pantalla, pasos, calendario
└── ui/                      Pantallas (inicio, apps, hábitos, pendientes, idioma, ajustes) y componentes
```

Fuentes: Silkscreen y VT323, licencia SIL Open Font License (ver `FONTS-OFL.txt`).
