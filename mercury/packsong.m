%---------------------------------------------------------------------------%
% Módulo principal del motor. Lee una consulta de la entrada estándar, la
% resuelve con los módulos empacador y reglas, y escribe la respuesta en la
% salida estándar. Los datos son términos de Mercury terminados en punto.
%
% Compilar:  mmc --make --linkage static packsong
%---------------------------------------------------------------------------%

:- module packsong.
:- interface.

:- import_module io.

% Punto de entrada del programa. !IO representa el estado de la entrada y
% salida antes y después de ejecutarse.

:- pred main(io::di, io::uo) is det.

%---------------------------------------------------------------------------%

:- implementation.

:- import_module empacador.
:- import_module list.
:- import_module reglas.
:- import_module string.
:- import_module tipos.

%---------------------------------------------------------------------------%

% io.read lee un término y lo convierte al tipo consulta. Regresa ok si lo
% pudo leer, eof si no había nada o error si el texto no es válido.

main(!IO) :-
    io.read(Lectura, !IO),
    (
        Lectura = ok(Consulta),
        atender(Consulta, !IO)
    ;
        Lectura = eof,
        responder_error("No se recibió ninguna consulta.", !IO)
    ;
        Lectura = error(Mensaje, Linea),
        responder_error(string.format("Consulta mal escrita (línea %d): %s",
            [i(Linea), s(Mensaje)]), !IO)
    ).

% Si la consulta es capacidad(...), es un empacado automático y después
% vienen los productos. Si es verificar(...), es un movimiento del modo juego.

:- pred atender(consulta::in, io::di, io::uo) is det.

atender(capacidad(PesoMax, ProductosMax), !IO) :-
    leer_productos([], Lectura, !IO),
    (
        Lectura = leidos(Productos),
        empacar(capacidad(PesoMax, ProductosMax), Productos, Resultado),
        (
            Resultado = empacado(Bolsas),
            list.foldl(escribir_termino, Bolsas, !IO)
        ;
            Resultado = no_empacado(Motivo),
            responder_error(Motivo, !IO)
        )
    ;
        Lectura = fallo(Motivo),
        responder_error(Motivo, !IO)
    ).
atender(verificar(Capacidad, Producto, Contenido), !IO) :-
    reglas.verificar(Capacidad, Producto, Contenido, Veredicto),
    escribir_termino(Veredicto, !IO).

%---------------------------------------------------------------------------%

% Resultado de leer los productos de la entrada.

:- type lectura
    --->    leidos(list(producto))
    ;       fallo(string).

% Lee productos hasta el fin de la entrada. Los va acumulando al revés y al
% final invierte la lista para conservar el orden de captura.

:- pred leer_productos(list(producto)::in, lectura::out, io::di, io::uo)
    is det.

leer_productos(Leidos, Lectura, !IO) :-
    io.read(Resultado, !IO),
    (
        Resultado = ok(Producto),
        leer_productos([Producto | Leidos], Lectura, !IO)
    ;
        Resultado = eof,
        Lectura = leidos(list.reverse(Leidos))
    ;
        Resultado = error(Mensaje, Linea),
        Lectura = fallo(string.format("Producto mal escrito (línea %d): %s",
            [i(Linea), s(Mensaje)]))
    ).

%---------------------------------------------------------------------------%

% Escribe un término con la sintaxis de Mercury y un punto al final. Sirve
% para las bolsas y para los veredictos.

:- pred escribir_termino(T::in, io::di, io::uo) is det.

escribir_termino(Termino, !IO) :-
    io.write(Termino, !IO),
    io.write_string(".\n", !IO).

% Escribe error("Motivo").

:- pred responder_error(string::in, io::di, io::uo) is det.

responder_error(Mensaje, !IO) :-
    io.write_string("error(", !IO),
    io.write(Mensaje, !IO),
    io.write_string(").\n", !IO).

%---------------------------------------------------------------------------%
:- end_module packsong.
%---------------------------------------------------------------------------%
