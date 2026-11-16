%---------------------------------------------------------------------------%
% Reparto de los productos en bolsas por primer ajuste. Los productos se
% ordenan y cada uno se coloca en la primera bolsa que lo acepte; si ninguna
% lo acepta, se abre una bolsa nueva.
%---------------------------------------------------------------------------%

:- module empacador.
:- interface.

:- import_module list.
:- import_module tipos.

% Resultado del empacado, las bolsas o el motivo por el que no se pudo.

:- type resultado
    --->    empacado(list(bolsa))
    ;       no_empacado(string).

% Reparte los productos en bolsas con la capacidad indicada.

:- pred empacar(capacidad::in, list(producto)::in, resultado::out) is det.

%---------------------------------------------------------------------------%

:- implementation.

:- import_module int.
:- import_module reglas.
:- import_module string.

%---------------------------------------------------------------------------%

% Antes de repartir se revisa que ningún producto pese más que la bolsa,
% porque no cabría en ninguna (R6). foldl aplica colocar a cada producto y
% lleva la lista de bolsas como acumulador.

empacar(Capacidad, Productos, Resultado) :-
    ( if producto_pesado(Capacidad, Productos, Pesado) then
        Resultado = no_empacado(string.format(
            "El producto \"%s\" (%d g) rebasa el límite de peso " ++
            "de la bolsa (%d g).",
            [s(Pesado ^ nombre), i(Pesado ^ peso), i(Capacidad ^ peso_max)]))
    else
        list.foldl(colocar(Capacidad), orden_de_proceso(Productos), [],
            Contenidos),
        Resultado = empacado(numerar(1, Contenidos))
    ).

% Primer producto que por sí solo pesa más que el límite de la bolsa.
% Falla si todos caben.

:- pred producto_pesado(capacidad::in, list(producto)::in, producto::out)
    is semidet.

producto_pesado(Capacidad, [Producto | Productos], Pesado) :-
    ( if Producto ^ peso > Capacidad ^ peso_max then
        Pesado = Producto
    else
        producto_pesado(Capacidad, Productos, Pesado)
    ).

%---------------------------------------------------------------------------%
% Ordenar
%---------------------------------------------------------------------------%

% Primero los productos no frágiles y al final los frágiles, cada grupo de
% mayor a menor peso. Como cada producto se pone encima de lo que ya tiene la
% bolsa, este orden también es el orden de acomodo, y así se cumplen R4 y R5.

:- func orden_de_proceso(list(producto)) = list(producto).

orden_de_proceso(Productos) = NoFragiles ++ Fragiles :-
    list.filter(es_fragil, Productos, Fragiles0, NoFragiles0),
    list.sort(mas_pesado_primero, NoFragiles0, NoFragiles),
    list.sort(mas_pesado_primero, Fragiles0, Fragiles).

% Compara dos productos para ordenarlos de mayor a menor peso.

:- pred mas_pesado_primero(producto::in, producto::in, comparison_result::out)
    is det.

mas_pesado_primero(A, B, Resultado) :-
    compare(Resultado, B ^ peso, A ^ peso).

%---------------------------------------------------------------------------%
% Colocar
%---------------------------------------------------------------------------%

% Coloca el producto encima de la primera bolsa que lo acepte; si ninguna lo
% acepta, abre una bolsa nueva. Cada bolsa es la lista de su contenido, de
% abajo hacia arriba.

:- pred colocar(capacidad::in, producto::in,
    list(list(producto))::in, list(list(producto))::out) is det.

colocar(_, Producto, [], [[Producto]]).
colocar(Capacidad, Producto, [Contenido | Contenidos], Resultado) :-
    ( if reglas.verificar(Capacidad, Producto, Contenido, valido) then
        Resultado = [Contenido ++ [Producto] | Contenidos]
    else
        colocar(Capacidad, Producto, Contenidos, Resultado0),
        Resultado = [Contenido | Resultado0]
    ).

% Convierte la lista de contenidos en bolsas numeradas a partir de N.

:- func numerar(int, list(list(producto))) = list(bolsa).

numerar(_, []) = [].
numerar(N, [Contenido | Contenidos]) =
    [bolsa(N, Contenido) | numerar(N + 1, Contenidos)].

%---------------------------------------------------------------------------%
:- end_module empacador.
%---------------------------------------------------------------------------%
