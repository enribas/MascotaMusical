# Mascota Musical

Una mascota flotante para tu Samsung. Al tocarla aparece un disco que gira con la portada, el artista, el disco y el año de la canción que suena. Dentro de la app aparecen artistas que te podrían gustar.

## Cómo probarla (paso a paso)

### 1. Instalar Android Studio
Descargalo gratis desde https://developer.android.com/studio e instalalo con las opciones por defecto.

### 2. Abrir el proyecto
1. Descomprimí el zip.
2. En Android Studio: **File > Open** y elegí la carpeta `MascotaMusical`.
3. Esperá a que termine de descargar cosas (barra de progreso abajo a la derecha). La primera vez tarda unos minutos y necesita internet.
4. Si aparece un mensaje que sugiere actualizar el "Android Gradle Plugin" o instalar el "SDK Platform 34", aceptá.

### 3. Preparar tu celular
1. **Ajustes > Acerca del teléfono > Información del software** y tocá 7 veces "Número de compilación".
2. Volvé a Ajustes: aparece **Opciones de desarrollador**. Entrá y activá **Depuración por USB**.
3. Conectá el celular a la compu con el cable USB y aceptá el cartel "¿Permitir depuración USB?".

### 4. Instalar la app
Arriba en Android Studio elegí tu celular en la lista de dispositivos y tocá el botón verde ▶ (Run).

### 5. Dar los permisos (dentro de la app)
Tocá los botones en orden:
1. **Mostrar sobre otras apps**: activá el interruptor.
2. **Leer qué canción suena**: activá "Mascota Musical" (Samsung muestra un aviso, aceptalo).
3. **Notificaciones**: tocá Permitir.

Después tocá **Activar mascota**.

### 6. Usarla
- Poné una canción en Samsung Music.
- Tocá la mascota: se abre la tarjeta con el disco girando.
- Arrastrala con el dedo para moverla. Tocala de nuevo para cerrar la tarjeta.
- Para sacarla: botón "Desactivar mascota" o "Cerrar mascota" en la notificación.
- Las recomendaciones se arman con los artistas que fuiste escuchando. Al principio la lista está vacía.

## Si algo no anda

- **El botón 2 no deja activar el permiso (aparece gris):** Ajustes > Aplicaciones > Mascota Musical > menú de tres puntos > "Permitir configuración restringida".
- **La mascota se cierra sola:** Ajustes > Aplicaciones > Mascota Musical > Batería > "Sin restricciones".
- **El año o el disco aparecen con "—":** el archivo no los trae y no se encontró la canción en internet. Revisá que tengas conexión.
- **La portada no aparece:** si el archivo no tiene portada incrustada, la app la busca en internet; si no la encuentra, muestra el disco violeta.
- **No detecta la canción:** asegurate de que el permiso 2 esté activo y volvé a poner play.

## Cómo está armado (por si querés tocar algo)

| Archivo | Qué hace |
|---|---|
| `MusicListenerService.kt` | Detecta qué canción suena |
| `MascotService.kt` | Dibuja la mascota flotante y la tarjeta |
| `MascotView.kt` | Dibujo de la mascota |
| `DiscView.kt` | Disco que gira con la portada |
| `DeezerApi.kt` | Busca año, disco, portada y artistas parecidos (API gratis de Deezer) |
| `Recommender.kt` | Arma la lista de artistas recomendados |
| `MainActivity.kt` | Pantalla principal con permisos y recomendaciones |
