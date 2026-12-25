# Las Perras de Anto: compañeros

Agrega cinco compañeros adultos al mod original (NeoForge 21.1, Minecraft 1.21.1, GeckoLib 4.7.2 o superior).

## Compilar

GitHub compila en cada push. El .jar está en **Actions**, dentro de la última ejecución, en **Artifacts**.

En tu PC, con Java 21:

    ./gradlew fullJar

Sale `build/libs/LasPerrasDeAnto-companions.jar`. Ya incluye el mod original, así que reemplaza al .jar anterior: no pongas los dos en `mods`.

## Cómo está armado

- `libs/LasPerrasDeAnto.jar`: el mod original compilado. El código nuevo usa sus cuerpos (`Physique`).
- `src/main/java/com/marvelmod/companion`: personajes, relación, menú y red.
- `CompanionKind.java`: los cinco personajes, sus regalos favoritos y su ventaja.
- `Bond.java`: puntos y niveles de la relación.
- `assets/anto_companions`: ropa (texturas 64x64) y textos.

## Relación

| Nivel | Se abre |
|---|---|
| 1 | Platicar, seguir, sentarse |
| 2 | Cambiar ropa |
| 3 | Abrazar |
| 5 | Ventaja (solo una activa a la vez) |
| 8 | Pasar la noche, con una cama cerca |
