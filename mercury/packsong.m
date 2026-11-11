%---------------------------------------------------------------------------%
% vim: ft=mercury ts=4 sw=4 et
%---------------------------------------------------------------------------%
%
% Archivo:   packsong.m   (módulo principal: contiene main/2)
% Proyecto:  PackSong - Empacador de productos ("cerillito") en Mercury
%
% QUÉ:  Programa de consola que hace de motor lógico de PackSong. Lee una
%       consulta de la entrada estándar, la resuelve con los módulos
%       empacador y reglas, y escribe la respuesta en la salida estándar.
%
% POR QUÉ: Mercury no tiene biblioteca de interfaces gráficas. La interfaz
%       se hizo en Java Swing y lanza este programa como proceso hijo cada
%       vez que necesita una respuesta. Comunicarse por texto mantiene las
%       dos partes independientes y permite probar el motor desde la
%       terminal:   packsong < pruebas/ejemplo.compra
%
% PARA QUÉ: Protocolo (todos los datos son términos de Mercury terminados
%       en punto, que se leen con io.read/3 y se escriben con io.write/3):
%
%   Empacado automático
%     Entrada:  capacidad(3000, 6).
%               producto("Cloro 1 L", limpieza, 1100, no).
%               ...                                   (hasta fin de archivo)
%     Salida:   bolsa(1, [producto(...), ...]).       (una línea por bolsa)
%           o:  error("Motivo").
%
%   Modo juego
%     Entrada:  verificar(capacidad(3000, 6), producto(...), [contenido]).
%     Salida:   valido.
%           o:  invalido("Motivo").
%           o:  error("Motivo").                     (datos imposibles)
%
% Compilar:  mmc --make packsong
%
%---------------------------------------------------------------------------%

:- module packsong.
:- interface.

:- import_module io.

    % Punto de entrada. El par (io::di, io::uo) representa el estado del
    % mundo: entra uno "destruible" y sale uno "único" nuevo. Así la
    % entrada y salida sigue siendo declarativa. !IO abrevia ese par.
    %
:- pred main(io::di, io::uo) is det.

%---------------------------------------------------------------------------%
%---------------------------------------------------------------------------%

:- implementation.

:- import_module empacador.
:- import_module list.
:- import_module reglas.
:- import_module string.
:- import_module tipos.

%---------------------------------------------------------------------------%

    % io.read/3 lee un término y lo convierte al tipo que se espera (aquí
    % "consulta", que se deduce de atender/3). El resultado es ok(Valor),
    % eof si no había nada, o error(Mensaje, Linea) si el texto no es un
    % término válido de ese tipo.
    %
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

%---------------------------------------------------------------------------%

    % Un switch sobre el tipo de consulta (el primer término leído).
    %
:- pred atender(consulta::in, io::di, io::uo) is det.

atender(Consulta, !IO) :-
    (
        % Empacado automático: después de la capacidad vienen los
        % productos.
        Consulta = capacidad(PesoMax, ProductosMax),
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
        )
    ;
        % Modo juego: un solo término con todo lo necesario.
        Consulta = verificar(Capacidad, Producto, Contenido),
        revisar_datos(Capacidad, [Producto | Contenido], Revision),
        (
            Revision = invalido(Motivo),
            responder_error(Motivo, !IO)
        ;
            Revision = valido,
            reglas.verificar(Capacidad, Producto, Contenido, Veredicto),
            escribir_termino(Veredicto, !IO)
        )
    ).

%---------------------------------------------------------------------------%

    % Resultado de leer los productos de la entrada.
    %
:- type lectura
    --->    leidos(list(producto))
    ;       fallo(string).

    % leer_productos(Leidos, Lectura, !IO):
    % Lee productos hasta el fin de la entrada. Es recursivo por la cola y
    % acumula en Leidos al revés (agregar al frente de una lista cuesta
    % O(1)); al final se invierte para conservar el orden de captura.
    %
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

    % Escribe cualquier término con la sintaxis de Mercury y un punto
    % final. Es polimórfico (T): sirve para bolsas y para veredictos.
    %
:- pred escribir_termino(T::in, io::di, io::uo) is det.

escribir_termino(Termino, !IO) :-
    io.write(Termino, !IO),
    io.write_string(".\n", !IO).

    % error("Motivo"). io.write sobre un string lo escribe entre comillas
    % y con las comillas internas escapadas.
    %
:- pred responder_error(string::in, io::di, io::uo) is det.

responder_error(Mensaje, !IO) :-
    io.write_string("error(", !IO),
    io.write(Mensaje, !IO),
    io.write_string(").\n", !IO).

%---------------------------------------------------------------------------%
:- end_module packsong.
%---------------------------------------------------------------------------%
