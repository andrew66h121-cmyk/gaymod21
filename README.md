# Cuerpos

Mod de NeoForge 21.1 para Minecraft 1.21.1. Cambia el cuerpo del jugador a hombre o mujer, con la forma de músculos del mod de Las Perras de Anto, rebote y nude.

## Compilar

    ./gradlew build

El jar sale en `build/libs/Cuerpos-1.2.1.jar`. En la carpeta `mods` va solo ese jar. Si ya está `Cuerpos-1.1.0.jar` o `Cuerpos-1.2.0.jar`, quítalo antes. El zip de GitHub Actions hay que abrirlo: el archivo que se copia es el `.jar` de adentro.

## Uso

Al entrar al mundo se abre el menú de cuerpo. También se abre con **B**.

- **Hombre**: pecho, pectorales, cintura y brazos con músculo.
- **Mujer**: busto, cintura más estrecha y cadera.
- **Nude**: quita la ropa y deja el cuerpo desnudo, con pene o vagina.
- El pene tiene un tamaño fijo para cada jugador. Su color sale del tono de la cara, un poco más oscuro.
- `/pene 1` a `/pene 5` elige el tamaño. El 5 sigue siendo proporcional y no llega a medio bloque. `/pene` muestra el tamaño actual.

El rebote sigue el paso, el salto y la caída: pectorales y glúteos en el hombre, senos y glúteos en la mujer.
