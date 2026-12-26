# Cuerpos

Mod de NeoForge 21.1 para Minecraft 1.21.1. Cambia el cuerpo del jugador a hombre o mujer, con silueta atlética u hourglass, rebote y nude. El gym de Las Perras de Anto engrosa ese mismo cuerpo.

## Compilar

    ./gradlew build

El jar sale en `build/libs/Cuerpos-1.2.5.jar`. En la carpeta `mods` va solo ese jar. Si ya está un jar anterior de Cuerpos, quítalo antes. El zip de GitHub Actions hay que abrirlo: el archivo que se copia es el `.jar` de adentro.

## Uso

Al entrar al mundo se abre el menú de cuerpo. También se abre con **B**.

- **Hombre**: hombros anchos, pectorales marcados, abdomen, cintura estrecha, cadera atlética, pene hacia adelante, brazos y piernas con volumen.
- **Mujer**: busto redondeado, cintura estrecha, cadera ancha, glúteos hacia atrás y muslos con forma.
- **Nude**: quita la ropa y deja el cuerpo desnudo, con pene o vagina.
- El pene tiene un tamaño fijo para cada jugador. Su color sale del tono de la cara, un poco más oscuro.
- `/pene 1` a `/pene 5` elige el tamaño. El 5 sigue siendo proporcional y no llega a medio bloque. `/pene` muestra el tamaño actual.

El rebote sigue el paso, el salto y la caída: pectorales y glúteos en el hombre, senos y glúteos en la mujer.
