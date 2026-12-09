<p align="center">
  <img src="docs/banner.png" alt="AbueloOS: un móvil que tus abuelos sí saben usar. Android para ellos, iPhone o Android para la familia. Gratis y open source." width="100%">
</p>

<p align="center">
  <a href="https://github.com/htsecurity/movil-abuelos/releases/latest"><img alt="Última versión" src="docs/badges/version.svg"></a>
  <a href="LICENSE"><img alt="Licencia MIT" src="docs/badges/licencia.svg"></a>
  <a href="#compilar"><img alt="Su móvil: Android 9 o superior" src="docs/badges/su-movil.svg"></a>
  <a href="#compilar"><img alt="La familia: iPhone con iOS 17 o Android 8" src="docs/badges/familia.svg"></a>
</p>

https://github.com/user-attachments/assets/cc6efa2a-49cb-4e83-a5f3-008a96c46759

<sub>1 minuto enseñando cómo funciona, con capturas reales y datos de ejemplo. Música original. Si no se reproduce: [descargar el vídeo](docs/abueloos-promo.mp4).</sub>

AbueloOS convierte un Android normal en un teléfono sencillo para personas mayores:
botones enormes con dibujos, las caras de la familia arriba, y nada que se pueda romper o desconfigurar.
AbueloOS Familia (iPhone o Android) deja a hijos y nietos ver cómo está y cambiarle cosas a distancia.

> *English:* AbueloOS turns a stock Android phone into a big-button, can't-break-it phone for elderly
> people, plus a family app (iPhone or Android) to check on it and change its settings remotely. MIT licensed.

**¿Lo quieres ya preparado?** Si no te apetece montarlo tú, apúntate a la
[lista de espera del móvil ya preparado](https://htsecurity.github.io/movil-abuelos/#lista) con tu correo o tu teléfono:
no pagas nada ahora, te contactamos cuando esté listo y decides entonces. **¿Te atascas montándolo?** Abre un
[issue](https://github.com/htsecurity/movil-abuelos/issues/new/choose) y te ayudamos. Los issues son públicos:
no pongas en ellos tu correo, tu teléfono ni datos de tu familia.

![AbueloOS en Android y AbueloOS Familia en iPhone](docs/capturas.jpg)

## Qué hace

**En su móvil (Android, AbueloOS)**

- Pantalla de inicio con 3 caras de la familia (marcación directa) y botones grandes:
  LLAMAR, FOTOS, CÁMARA, RADIO, WHATSAPP (si está instalado) y, si queda un hueco, AYUDA (llama al primer contacto).
- Pulsación «anti-roce»: un botón solo responde si se aprieta de verdad (≥ 95 ms), con clic y vibración.
- Teléfono a pantalla completa con letra gigante; manos libres al contestar.
- Si llama alguien de la familia marcado como «descolgar solo», lo anuncia en voz alta y descuelga.
- Bloqueo opcional de números desconocidos y ocultos, con «espera al médico» (3 h sin bloqueo).
- Avisos de medicinas a pantalla completa («¿Te la has tomado ya?»), con aviso suave después de una llamada.
- Despertador que ella misma pone con un botón, y que le da los buenos días con la fecha.
- Cámara de 2 botones, con lupa 3× y linterna para leer letra pequeña.
- Radio de 4 emisoras con un solo toque.
- Modo silencio automático en lugares marcados (misa, médico) y vuelta al sonido al salir.
- Como «propietario del dispositivo» impide cambiar el idioma, poner modo avión, desinstalar apps o resetearlo.

**En el móvil de la familia (AbueloOS Familia, iPhone o Android)**

- Batería, si ya ha usado el móvil hoy y, si lo permite, dónde está.
- Contactos y orden de las caras de marcación rápida.
- Medicinas con su hora.
- Despertadores: los que pone ella y los que le pones tú, y si lo ha apagado hoy.
- Botones de su pantalla (radio, banco, WhatsApp) con vista previa en directo.
- Llamadas: manos libres, bloqueo de desconocidos, «espera al médico» y palabra secreta contra estafas.

Los cambios hechos en la app de la familia llegan a su móvil en el siguiente sincronizado (cada 3 minutos).

![AbueloOS Familia en Android: estado, contactos, medicinas y vista previa de su pantalla](docs/familia-android.jpg)

## ¿No sabes programar?

Puedes configurarlo con ayuda de [freevibe](https://github.com/htsecurity/freevibe), un agente de IA para la terminal
que funciona con modelos gratis, sin cuenta, sin clave y sin tarjeta. Ábrelo en la carpeta de este proyecto y pídele, por ejemplo,
«ayúdame a compilar AbueloOS y preparar el móvil de mi abuela». Por defecto te pide permiso antes de cambiar archivos o ejecutar comandos.

freevibe todavía está en desarrollo y le falta mucho trabajo. La idea es que programar con IA sea accesible para todo el mundo,
así que cualquier feedback es bienvenido: en sus [issues](https://github.com/htsecurity/freevibe/issues) o en los de este proyecto.

> *English:* not a developer? [freevibe](https://github.com/htsecurity/freevibe) is a free AI coding agent for the terminal
> that can walk you through the setup. It is still early and needs a lot of work; feedback is very welcome.

## Despertador

En su pantalla de inicio sale el botón **DESPERTADOR**. Dentro ve sus alarmas en tarjetas grandes («⏰ 8:30» con
QUITAR) y pone la hora con botones enormes de + y − (horas de una en una, minutos de 15 en 15) y un único GUARDAR,
sin ruedas ni teclados. Su móvil le confirma en voz alta «Te despertaré a las ocho y media de la mañana». La próxima
alarma se ve en la cabecera («⏰ Mañana 8:30»).

Las alarmas suenan todos los días a su hora, aunque el móvil esté bloqueado o sin internet, con el mismo sonido que
los avisos. La pantalla dice y lee «Buenos días, {nombre}. Hoy es martes, 8 de diciembre» y tiene un solo botón,
**¡YA ME HE LEVANTADO!**, sin posponer. Si nadie lo pulsa, deja de sonar a los 10 minutos. Si la alarma tiene una
grabación en `family_voice_audio_url`, suena una vez después del saludo (necesita internet; las apps de la familia
todavía no suben grabaciones).

En la app de la familia:

- **Medicinas > Despertadores**: ves, añades, cambias y quitas despertadores. Los suyos llevan «Puesta por ella», y
  cada uno dice si lo apagó hoy («Apagada hoy a las 8:31»).
- **Su móvil > Despertador**: «Puede poner alarmas» (enciende o quita el botón; las alarmas que ya tiene siguen
  sonando) y el máximo de alarmas que puede poner ella (de 1 a 5, por defecto 2).

Necesita la migración `005` en la nube. Sin ella, su móvil hace sonar las alarmas que ponga pero no las sube hasta
que la apliques, y en la app de la familia los despertadores salen desactivados.

## Estructura

| Carpeta | Qué hay |
| --- | --- |
| `android/` | AbueloOS (Java, sin Gradle). `build.sh` compila con aapt2/javac/d8 en segundos. |
| `ios/` | AbueloOS Familia para iPhone (SwiftUI, iOS 17). Proyecto generado con XcodeGen. |
| `familia-android/` | AbueloOS Familia para Android 8 o superior (Java, sin Gradle, igual que `android/`). |
| `backend/supabase/migrations/` | Esquema de la base de datos (Supabase / Postgres). |
| `scripts/` | Preparar un móvil por USB (`provision_phone.sh`) y conectarlo a la nube (`connect_cloud.sh`). |
| `docs/` | La web del proyecto (GitHub Pages) con la lista de espera, y el material de promoción. |
| `backend/waitlist/` | Base de datos de la lista de espera, separada de la de la familia. Ver su `README.md`. |

## Compilar

**Android** (macOS con Homebrew):

```bash
brew install openjdk python pillow
brew install --cask android-commandlinetools android-platform-tools
export JAVA_HOME="$(brew --prefix openjdk)/libexec/openjdk.jdk/Contents/Home"
sdkmanager "platforms;android-36" "build-tools;35.0.0"
bash android/build.sh
```

La primera compilación crea tu propia clave de firma en `android/keystore/` y guarda su contraseña en `.env`.
No las subas a ningún sitio y guárdalas: las actualizaciones tienen que firmarse con la misma clave.

**App de la familia en Android** (con lo mismo instalado):

```bash
bash familia-android/build.sh
adb install familia-android/familia.apk
```

Tiene su propia clave en `familia-android/keystore/`, con la contraseña en `familia-android/keystore/familia.pass`.
Guarda esa carpeta igual que la otra.

**iPhone**:

```bash
brew install xcodegen
cd ios && xcodegen generate && open AbueloOSFamilia.xcodeproj
```

Sin nube, la app enseña una familia de ejemplo para probarla.

## Preparar el móvil

1. Móvil recién reseteado: completa la bienvenida **sin** cuenta de Google (debe haber 0 cuentas).
2. Activa las opciones de desarrollador y la depuración USB.
3. Conéctalo por USB y ejecuta `bash scripts/provision_phone.sh`.

El script instala AbueloOS, lo hace propietario del dispositivo, lanzador y teléfono por defecto, y da los permisos.
Si dejas el APK oficial de WhatsApp en `vendor/WhatsApp.apk`, también lo instala (comprueba antes que lo firma WhatsApp).
AbueloOS bloquea el reseteo desde Ajustes. Para quitarlo, resetea el móvil de fábrica desde el modo recovery.

## Conectar la nube

1. Crea un proyecto en [Supabase](https://supabase.com) y ejecuta las migraciones de `backend/supabase/migrations/` en orden.
2. Añade a `.env` las líneas de `.env.example` y rellena la URL, la clave `anon` y el id del abuelo (por ejemplo `carmen`).
   Si `.env` ya existe, no lo sustituyas: guarda la contraseña de tu clave de firma.
3. Con el móvil por USB: `bash scripts/connect_cloud.sh`.
4. En la app de la familia (iPhone o Android), pulsa la nube de arriba a la derecha y pega la misma URL y clave.

⚠️ La migración `002` es para **una sola familia**: quien tenga la clave `anon` puede leer **y cambiar** los datos
de esa familia: ver la última posición del móvil, cambiar contactos (incluido «descolgar solo»), medicinas, la palabra
secreta o quitar el bloqueo de desconocidos. Trátala como una contraseña y no la metas en ninguna web. Antes de usarlo con varias familias
hay que cambiar esas reglas por otras basadas en Supabase Auth.

¿No consigues vincular la app de la familia con su móvil? Comprueba que los dos usan la misma URL y la misma clave, y que
el móvil tiene internet. Si sigue sin ir, abre un [issue](https://github.com/htsecurity/movil-abuelos/issues/new/choose)
contando qué móviles usáis y qué ves en pantalla (sin pegar la clave, correos ni teléfonos).

## Privacidad

- Los datos de la familia solo van al proyecto de Supabase que tú configures. No hay analítica.
  (La radio y WhatsApp se conectan, claro, a sus propios servidores.)
- Los mapas de la app de la familia vienen de Apple Maps (iPhone) o de OpenStreetMap (Android): al verlos,
  ese servicio sabe qué zona del mapa estás mirando. «Abrir en Mapas» le pasa su posición a la app de mapas de tu móvil.
- La posición solo se envía si el móvil tiene permiso de ubicación; se renueva cada 10 minutos.
- `.env`, las claves de firma y las fotos de la familia están en `.gitignore`.

## Licencia

MIT. Ver [LICENSE](LICENSE). Los dibujos de los botones (`android/res_nano/`, `ios/Resources/`, `familia-android/res/`) están incluidos bajo la misma licencia.
Los logotipos de las emisoras de radio no se incluyen: son marcas de sus dueños y el botón muestra el nombre de la emisora.
