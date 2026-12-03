# QvaNauta

Cliente Android propio para el portal Nauta (paquete `qvanauta.cu`). Código escrito desde cero.

## Funciones
- Cuentas guardadas (cifradas con Android Keystore): tocar para conectar, mantener pulsado para editar o eliminar.
- Al conectar se muestra el tiempo **transcurrido** y el **restante** (el restante se consulta al portal al iniciar y cada minuto; entre consultas se descuenta localmente).
- Si falla el cierre de sesión: se avisa, se espera 3 s, se detiene el contador y se puede volver a iniciar sesión.
- Si el Wi-Fi se pierde 15 s seguidos, la sesión se detiene sola (no se puede cerrar en el portal sin Wi-Fi).
- **Botón flotante** arrastrable. En Ajustes se activan por separado: tiempo transcurrido (activado), tiempo restante (activado), botón de salir (apagado) y medidor de velocidad en KB/s o MB/s (apagado). Arrástralo a la parte inferior central para ocultarlo hasta la próxima sesión.
- **Actualizar tiempo restante**: botón en la pantalla principal, acción en la notificación y botón en el widget. Consulta el tiempo real al portal, que lo recarga mientras se navega.
- **Widget de una cuenta** (3x1, redimensionable hasta 4x1): al colocarlo eliges la cuenta; un toque inicia sesión. No tiene botón de salir.
- **Widget de tiempo restante** (3x1, redimensionable hasta 4x1): cuenta atrás en la pantalla de inicio con botón de actualizar. Alternativa al botón flotante.
- Notificación con cronómetro y acción "Cerrar sesión".

## Compilar el APK
1. Instala Android Studio (Koala o más nuevo) y abre la carpeta `QvaNauta`.
2. Deja que sincronice Gradle (necesita internet la primera vez).
3. APK de prueba, ya firmado con la clave de depuración:
   `Build > Build Bundle(s) / APK(s) > Build APK(s)`
   Resultado: `app/build/outputs/apk/debug/app-debug.apk`
4. APK de distribución: `Build > Generate Signed Bundle / APK`.

## Primer uso
1. Abre la app, concede notificaciones y, en Ajustes, el permiso "Mostrar sobre otras apps".
2. Añade tu cuenta (`usuario@nauta.com.cu`).
3. Conéctate a la Wi-Fi NAUTA y toca la tarjeta.
4. Mantén pulsado un espacio libre del escritorio, elige Widgets, añade QvaNauta y escoge la cuenta.

## Pendiente de verificar en una red NAUTA real
`net/NautaClient.kt` usa los endpoints del portal (`/LoginServlet`, `/LogoutServlet`,
`/EtecsaQueryServlet`, cuya respuesta con el tiempo restante se interpreta como HH:MM:SS o segundos) y los campos del formulario (`CSRFHW`, `wlanuserip`, `ATTRIBUTE_UUID`)
escritos de memoria, sin poder probarlos. Si el login falla, revisa ahí primero.
Si el certificado del portal no lo acepta el sistema, hay que fijar ese certificado
en lugar de desactivar la validación TLS.
