%---------------------------------------------------------------------------%
% vim: ft=mercury ts=4 sw=4 et
%---------------------------------------------------------------------------%
%
% Archivo:   empacador.m
% Proyecto:  PackSong - Empacador de productos ("cerillito") en Mercury
%
% QUÉ:  El mecanismo de reparto por primer ajuste (first-fit) de la
%       sección 6 de la documentación:
%         1. revisar que los datos se puedan empacar;
%         2. ordenar: no frágiles de mayor a menor peso y después los
%            frágiles, también de mayor a menor peso;
%         3. colocar cada producto en la primera bolsa que lo acepte
%            (según reglas.verificar/4) o abrir una bolsa nueva;
%         4. numerar las bolsas.
%
% POR QUÉ: Como cada producto se pone siempre ENCIMA de lo que ya tiene la
%       bolsa, el orden de proceso es también el orden de acomodo. Con el
%       orden del paso 2, R4 y R5 se cumplen sin reacomodar nada.
%       La aceptación de una bolsa usa el mismo verificar/4 del modo juego,
%       de modo que ambos modos aplican exactamente las mismas reglas.
%
% PARA QUÉ: Lo llama el programa principal (packsong.m) cuando la consulta
%       es un empacado automático.
%
%---------------------------------------------------------------------------%

:- module empacador.
:- interface.

:- import_module list.
:- import_module tipos.

    % Resultado del empacado automático.
    %
:- type resultado
    --->    empacado(list(bolsa))
    ;       no_empacado(string).        % motivo para el usuario

    % empacar(Cap, Productos, Resultado):
    % Reparte Productos en bolsas de capacidad Cap.
    %
:- pred empacar(capacidad::in, list(producto)::in, resultado::out) is det.

    % revisar_datos(Cap, Productos, Veredicto):
    % Detecta antes de repartir los casos que harían imposible el empacado:
    % capacidad no positiva, lista vacía, producto sin nombre, peso no
    % positivo o producto que por sí solo rebasa el límite de peso (R6).
    %
:- pred revisar_datos(capacidad::in, list(producto)::in, veredicto::out)
    is det.

    % Orden en que se procesan (y por lo tanto se apilan) los productos.
    %
:- func orden_de_proceso(list(producto)) = list(producto).

    % colocar(Cap, P, Bolsas0, Bolsas): primer ajuste de un producto.
    % Cada bolsa es la lista de su contenido, de abajo hacia arriba.
    %
:- pred colocar(capacidad::in, producto::in,
    list(list(producto))::in, list(list(producto))::out) is det.

%---------------------------------------------------------------------------%
%---------------------------------------------------------------------------%

:- implementation.

:- import_module int.
:- import_module reglas.
:- import_module string.

%---------------------------------------------------------------------------%

    % Un switch sobre el veredicto: el compilador comprueba que se traten
    % los dos casos (valido / invalido), por eso el predicado es det.
    %
    % list.foldl aplica colocar/4 a cada producto llevando como
    % acumulador la lista de bolsas: es el "ciclo" del algoritmo escrito
    % de forma declarativa.
    %
empacar(Capacidad, Productos, Resultado) :-
    revisar_datos(Capacidad, Productos, Revision),
    (
        Revision = invalido(Motivo),
        Resultado = no_empacado(Motivo)
    ;
        Revision = valido,
        Orden = orden_de_proceso(Productos),
        list.foldl(colocar(Capacidad), Orden, [], Contenidos),
        Resultado = empacado(numerar(1, Contenidos))
    ).

%---------------------------------------------------------------------------%

revisar_datos(Capacidad, Productos, Veredicto) :-
    ( if
        ( Capacidad ^ peso_max =< 0
        ; Capacidad ^ productos_max =< 0
        )
    then
        Veredicto = invalido("La capacidad de la bolsa debe ser mayor que cero.")
    else if
        Productos = []
    then
        Veredicto = invalido("La lista de productos está vacía.")
    else if
        buscar(sin_nombre, Productos, _)
    then
        Veredicto = invalido("Hay un producto sin nombre.")
    else if
        buscar(sin_peso, Productos, SinPeso)
    then
        Veredicto = invalido(string.format(
            "El producto \"%s\" debe pesar más de 0 g.",
            [s(SinPeso ^ nombre)]))
    else if
        buscar(rebasa_limite(Capacidad), Productos, Pesado)
    then
        Veredicto = invalido(string.format(
            "El producto \"%s\" (%d g) rebasa el límite de peso " ++
            "de la bolsa (%d g).",
            [s(Pesado ^ nombre), i(Pesado ^ peso), i(Capacidad ^ peso_max)]))
    else
        Veredicto = valido
    ).

    % buscar(Condicion, Lista, X): X es el primer elemento de Lista que
    % cumple Condicion. Condicion es un predicado de orden superior: se
    % recibe como dato y se llama como Condicion(Producto).
    %
:- pred buscar(pred(producto)::in(pred(in) is semidet),
    list(producto)::in, producto::out) is semidet.

buscar(Condicion, [Producto | Productos], Encontrado) :-
    ( if Condicion(Producto) then
        Encontrado = Producto
    else
        buscar(Condicion, Productos, Encontrado)
    ).

:- pred sin_nombre(producto::in) is semidet.

sin_nombre(Producto) :-
    string.strip(Producto ^ nombre) = "".

:- pred sin_peso(producto::in) is semidet.

sin_peso(Producto) :-
    Producto ^ peso =< 0.

    % Con aplicación parcial, rebasa_limite(Capacidad) es un predicado de
    % un solo argumento que se le pasa a buscar/3.
    %
:- pred rebasa_limite(capacidad::in, producto::in) is semidet.

rebasa_limite(Capacidad, Producto) :-
    Producto ^ peso > Capacidad ^ peso_max.

%---------------------------------------------------------------------------%
% Clasificar y ordenar (pasos 1 y 2)
%---------------------------------------------------------------------------%

    % list.filter separa la lista en dos según es_fragil/1.
    % list.sort/3 recibe la comparación como predicado y es ESTABLE: los
    % productos de igual peso conservan el orden en que se capturaron.
    %
orden_de_proceso(Productos) = NoFragiles ++ Fragiles :-
    list.filter(es_fragil, Productos, Fragiles0, NoFragiles0),
    list.sort(mas_pesado_primero, NoFragiles0, NoFragiles),
    list.sort(mas_pesado_primero, Fragiles0, Fragiles).

    % Orden descendente por peso: se comparan los pesos al revés (B con A).
    %
:- pred mas_pesado_primero(producto::in, producto::in, comparison_result::out)
    is det.

mas_pesado_primero(A, B, Resultado) :-
    compare(Resultado, B ^ peso, A ^ peso).

%---------------------------------------------------------------------------%
% Asignar y abrir bolsa (pasos 3 y 4)
%---------------------------------------------------------------------------%

    % Cláusulas de Horn del primer ajuste:
    %   Colocar(p, [], [[p]]).                                (abrir bolsa)
    %   Colocar(p, [b|bs], [b+p|bs]) ← Acepta(b, p).           (primera que sirve)
    %   Colocar(p, [b|bs], [b|bs'])  ← ¬Acepta(b, p) ∧ Colocar(p, bs, bs').
    %
    % "Acepta" es reglas.verificar(..., valido). Se llama con el último
    % argumento ya fijo (valido): Mercury lo convierte en una prueba que
    % tiene éxito o falla (modo implícito).
    %
colocar(_, Producto, [], [[Producto]]).
colocar(Capacidad, Producto, [Contenido | Contenidos], Resultado) :-
    ( if reglas.verificar(Capacidad, Producto, Contenido, valido) then
        Resultado = [Contenido ++ [Producto] | Contenidos]
    else
        colocar(Capacidad, Producto, Contenidos, Resultado0),
        Resultado = [Contenido | Resultado0]
    ).

    % Convierte la lista de contenidos en bolsas numeradas desde N.
    %
:- func numerar(int, list(list(producto))) = list(bolsa).

numerar(_, []) = [].
numerar(N, [Contenido | Contenidos]) =
    [bolsa(N, Contenido) | numerar(N + 1, Contenidos)].

%---------------------------------------------------------------------------%
:- end_module empacador.
%---------------------------------------------------------------------------%
