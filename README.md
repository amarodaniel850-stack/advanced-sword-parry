# Advanced Sword Parry (Minecraft 1.20.1 · Forge 47.2.0+ · Java 17)

## Como obtener el .jar sin instalar nada (GitHub Actions)
1. Crea un repositorio en GitHub y sube TODO el contenido de esta carpeta (incluida `.github`).
2. Entra en la pestana **Actions** -> workflow **Build mod** (se ejecuta solo al subir; o "Run workflow").
3. Cuando termine, descarga el artefacto **swordparry-jar**, descomprimelo y copia
   `swordparry-1.0.0.jar` a la carpeta `mods/` (Forge 1.20.1). Debe estar en cliente y servidor.

## Compilar en tu PC
Necesitas JDK 17 y Gradle 8.1.1: `gradle build` -> `build/libs/swordparry-1.0.0.jar`.

## Uso
Mantén el click derecho con una espada (sin cooldown: cada pulsacion abre una ventana de 0.35 s).
- **Parry perfecto** (golpe dentro de la ventana): dano cancelado, chispas, sonido, retroceso y aturdimiento al atacante,
  proyectiles devueltos y efecto **Fuerza** (se acumula con parrys perfectos seguidos).
- **Choque comun** (golpe despues de la ventana): dano -50%, pocas chispas, pequeno retroceso. Se puede seguir usando.
- Tras **4 choques comunes seguidos** la guardia se bloquea 1.5 s.
- Compatible con First Person Model: se detecta solo y la animacion pasa al brazo del cuerpo.

## Configuracion
`config/swordparry-common.toml` (servidor: ventana, cooldown, angulo, retroceso...)
`config/swordparry-client.toml` (cantidad/gravedad de particulas, animacion, flash, FOV).
