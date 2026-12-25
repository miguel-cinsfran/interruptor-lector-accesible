# Interruptor de lector accesible

Aplicación de Android que enciende o apaga el lector de pantalla con un
botón o manteniendo apretadas las dos teclas de volumen un momento.

## Por qué nació

En un Redmi Note 14 Pro, las llamadas y los mensajes dejaban de sonar unas horas
después de reiniciar. El teléfono solo vibraba, aunque el volumen estaba alto y
no estaba en silencio. Al reiniciarlo volvía el sonido, y al rato se perdía otra
vez.

La causa era el atajo de accesibilidad de Android, el de mantener apretadas las
dos teclas de volumen. Cada vez que enciende o apaga el lector toca un aviso, y
ese sonido queda abierto aunque ya no se oiga. El sistema admite una cantidad
limitada de sonidos abiertos. Quien usa el atajo muchas veces por día llena ese
cupo, y a partir de ahí el teléfono no puede tocar ni el tono de llamada. En ese
Redmi había 97 avisos abiertos.

El código de Android que toca el aviso y no lo cierra es común a todas las
marcas, así que puede pasar en otros teléfonos. Solo se comprobó en ese Xiaomi,
con HyperOS 3.

Esta aplicación hace lo mismo que el atajo, pero usa siempre los mismos dos
sonidos y no los acumula.

## Cómo funciona

La aplicación tiene dos pestañas:

- *Inicio* muestra si el lector está encendido y un botón para cambiarlo.
- *Configuración* activa o desactiva el gesto de las teclas y permite elegir
  qué lector se enciende, entre los instalados. Elegir uno no enciende ni
  apaga nada en ese momento. Desde ahí también se abre la guía de preparación.

Las teclas no tienen que bajar a la vez: se puede apretar una, después la
otra, y mantener las dos hasta que suene el aviso. El gesto funciona también
con el teléfono bloqueado, siempre que la pantalla esté encendida. El teléfono
vibra una vez y suena un golpe si el lector se enciende, y vibra dos veces y
suena dos golpes si se apaga. La aplicación solo habla cuando no pudo
cambiarlo, para no encimarse con el lector, y dice si la causa es que falta
preparar la aplicación.

Mientras el gesto está activado, reemplaza al atajo de accesibilidad de
Android; al desactivarlo, ese atajo vuelve como estaba. El volumen queda igual
que antes de apretar.

El gesto usa un servicio de accesibilidad que solo recibe las teclas: no lee
la pantalla. Con el gesto desactivado, el servicio no corre. La aplicación no
usa internet.

## Instalación

El APK se descarga de
[Releases](https://github.com/miguel-cinsfran/interruptor-lector-accesible/releases/latest)
y se instala desde el propio teléfono. Con Android 12 o posterior no hace falta
una computadora.

La primera vez se abre una guía de cuatro pasos. Cada uno dice qué hacer, abre
la pantalla que corresponde y avisa cuando quedó hecho:

1. Activar la aplicación en los ajustes de accesibilidad.
2. Asignar al lector el *Gesto de accesibilidad* de Android, o el *Botón de
   accesibilidad* si el teléfono se maneja con botones de navegación.
3. Permitir que siga funcionando en segundo plano.
4. Probar el gesto.

Android no deja que una aplicación encienda otra por su cuenta. Lo que hace esta
es pulsar por la persona el atajo de accesibilidad del paso 2, y Android cambia
el lector. Por eso, con el *Gesto de accesibilidad* asignado, deslizar dos dedos
hacia arriba desde el borde de abajo también lo cambia.

### Con una computadora

En Android 10 y 11 ese camino no existe, y la aplicación necesita un permiso que
solo se da con `adb`, con la depuración USB activada:

    adb install interruptor-lector-accesible.apk
    adb shell pm grant com.miguelcinsfran.interruptorlector android.permission.WRITE_SECURE_SETTINGS

En versiones posteriores es opcional. Con el permiso, la aplicación cambia el
lector directamente y permite elegir cuál. Si además se siguió la guía, el atajo
de Android queda como respaldo.

El permiso se conserva al reiniciar el teléfono y se pierde al desinstalar la
aplicación. También se pierde, aunque es raro, si Android deshace por su cuenta
una actualización del sistema de Google Play instalada antes de darlo. En los
teléfonos Xiaomi, el segundo comando necesita que esté activada la opción
*Depuración USB (Ajustes de seguridad)*.

## Teléfonos probados

Se probó únicamente en un Redmi Note 14 Pro, con Android 16 y HyperOS 3, y
el lector SandFly. En otras marcas, versiones y lectores puede comportarse de
otra forma.

## Si el teléfono ya dejó de sonar

La aplicación evita que el problema vuelva, pero no puede cerrar los sonidos
que el atajo ya dejó abiertos. Para eso hay que reiniciar el teléfono, o solo su
interfaz desde la computadora:

    adb shell am crash com.android.systemui

## Con qué está hecha

Kotlin y las vistas propias de Android, sin bibliotecas externas. JUnit se
usa solo en las pruebas.

## Desde el código

Hace falta el SDK de Android 36 y un JDK 17 o posterior. En Windows:

    gradlew.bat test               corre las pruebas
    gradlew.bat assembleRelease    compila la aplicación

En Linux o macOS se usa `./gradlew`. Para firmar el APK se crea
`firma/firma.properties` con las claves `archivo`, `contrasena` y `alias`.
Sin ese archivo, el APK sale sin firmar.

## Licencia

GPL-3.0. Ver [LICENSE](LICENSE).
