# PackSong — Empacador de productos en Mercury

Sistema tipo *cerillito* que reparte una compra en bolsas respetando reglas de
compatibilidad, acomodo y capacidad. La **lógica** está escrita en
[Mercury](https://mercurylang.org) (lenguaje lógico-funcional) y la **interfaz
gráfica** en Java Swing. Las dos partes se comunican por texto: la GUI lanza el
motor de Mercury como proceso hijo y le envía términos por la entrada estándar.

Proyecto de *Programación Lógica y Funcional* — TecNM, Instituto Tecnológico de
Chihuahua II.

## Estructura

```
PackSong/
├── compilar.bat          Compila la GUI (y el motor si hay Mercury en el PATH)
├── ejecutar.bat          Abre la aplicación
├── mercury/              Motor lógico (Mercury)
│   ├── packsong.m        main/2: lee la consulta y escribe la respuesta
│   ├── empacador.m       Reparto first-fit
│   ├── reglas.m          Reglas R1–R7 y verificar/4
│   ├── tipos.m           Tipos compartidos
│   ├── compilar.sh/.bat  mmc --make packsong
│   └── pruebas/          Consultas de prueba (packsong < archivo)
├── gui/                  Interfaz (Java Swing, JDK 17+)
│   ├── src/packsong/     VentanaPrincipal (main), VentanaResultado,
│   │                     VentanaJuego, PanelBolsa, Motor, Producto
│   ├── recursos/         Icono
│   └── compilar.bat/.sh
├── doc/
│   ├── tecnica/          Documentación técnica (LaTeX) + bocetos
│   ├── manual/           Manual de usuario de la GUI (LaTeX) + capturas
│   ├── bocetos/          Bocetos HTML de la GUI
│   └── img/              Logotipos de la portada (agregar aquí)
└── dist/                 Salida: PackSong.jar y packsong.exe (no se versiona)
```

## Compilar y ejecutar

1. **Motor (Mercury)** — en la terminal *MSYS2 UCRT64*, con Mercury instalado
   en `C:\mercury`:

   ```sh
   export PATH=/c/mercury/bin:$PATH
   cd mercury && ./compilar.sh          # deja dist/packsong.exe
   ./pruebas/probar.sh                  # opcional: corre las pruebas
   ```

2. **Interfaz (Java)** — en `cmd` o PowerShell: `compilar.bat`
   (deja `dist/PackSong.jar`).

3. **Ejecutar**: `ejecutar.bat` o `java -jar dist/PackSong.jar`.

La GUI busca `packsong.exe` en la carpeta actual, en `dist/` y en `mercury/`,
así que debe abrirse desde la carpeta del proyecto (como hace `ejecutar.bat`).

La instalación de Mercury en Windows (MSYS2) se describe paso a paso en el
manual de usuario (`doc/manual`).

## Protocolo GUI ↔ motor

```
Empacado:   capacidad(3000, 6).               →  bolsa(1, [producto(...), ...]).
            producto("Cloro 1 L", limpieza, 1100, no).     ...
            ...                                   o  error("motivo").

Modo juego: verificar(capacidad(3000, 6),     →  valido.
                      producto(...), [...]).      o  invalido("R1: ...").
```
