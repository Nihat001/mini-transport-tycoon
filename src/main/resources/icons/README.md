Paprika Transit icon assets live in this folder.

The generated PNG files are the official Paprika Transit application icons.
They show a red paprika pepper with a curved cream road running through it,
a small green stem, a dark outline, and simple game-friendly styling readable
at small desktop icon sizes.

Generated PNG filenames:
- paprika-transit-16.png
- paprika-transit-32.png
- paprika-transit-64.png
- paprika-transit-128.png
- paprika-transit-256.png

GameIconLoader loads any of these files that exist from the classpath. If no
PNG icon is present, it generates a small JavaFX fallback icon at runtime.

To regenerate the PNG files, run tools/GeneratePaprikaTransitIcons.java from
the project root with a JDK.
