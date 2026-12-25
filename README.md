# Interruptor de lector accesible

Aplicación de Android que enciende o apaga el lector de pantalla con un
botón o manteniendo apretadas las dos teclas de volumen un momento.

Nació de una falla concreta. En un Redmi Note 14 Pro, las llamadas y los
mensajes dejaban de sonar a las pocas horas de reiniciar y el teléfono solo
vibraba. La causa era el atajo de accesibilidad de Android: cada vez que se
usa, toca un aviso y no lo cierra. Con unas decenas de usos se llena el cupo
de sonidos del sistema. Esta aplicación hace lo mismo que ese atajo sin
dejar nada abierto.

## Cómo funciona

La aplicación tiene dos pestañas:

- *Inicio* muestra si el lector está encendido y un botón para cambiarlo.
- *Configuración* activa o desactiva el gesto de las teclas y permite elegir
  qué lector se enciende, entre los instalados. Elegir uno no enciende ni
  apaga nada en ese momento.

Las teclas no tienen que bajar a la vez: se puede apretar una, después la
otra, y mantener las dos hasta que suene el aviso. El gesto funciona también
con el teléfono bloqueado, siempre que la pantalla esté encendida. El teléfono
vibra una vez y suena un golpe si el lector se enciende, y vibra dos veces y
suena dos golpes si se apaga. La aplicación solo habla cuando no pudo
cambiarlo, para no encimarse con el lector, y dice si la causa es que falta el
permiso.

Mientras el gesto está activado, reemplaza al atajo de accesibilidad de
Android; al desactivarlo, ese atajo vuelve como estaba. El volumen queda igual
que antes de apretar.

El gesto usa un servicio de accesibilidad que solo recibe las teclas: no lee
la pantalla. Con el gesto desactivado, el servicio no corre. La aplicación no
usa internet.

## Instalación

El APK se descarga de
[Releases](https://github.com/miguel-cinsfran/interruptor-lector-accesible/releases/latest).
Hace falta Android 10 o posterior y una computadora con `adb`. El permiso se
da una sola vez, con la depuración USB activada:

    adb install interruptor-lector-accesible.apk
    adb shell pm grant com.miguelcinsfran.interruptorlector android.permission.WRITE_SECURE_SETTINGS

Al activar el gesto por primera vez, Android pregunta si la aplicación puede
seguir funcionando en segundo plano. Hay que aceptar: sin eso, algunos teléfonos
la detienen y el gesto deja de responder.

El permiso se conserva al reiniciar el teléfono y se pierde al desinstalar
la aplicación. En los teléfonos Xiaomi, el segundo comando necesita que esté
activada la opción *Depuración USB (Ajustes de seguridad)*.

También se pierde, aunque es raro, si Android deshace por su cuenta una
actualización del sistema de Google Play instalada antes de darlo. En ese caso
se da otra vez con el mismo comando, sin reinstalar nada.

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
