%---------------------------------------------------------------------------%
% Reglas de empacado R1 a R7, escritas como hechos y reglas, y el predicado
% verificar, que indica si un producto puede ir encima de una bolsa y, si no,
% cuál es la primera regla que no se cumple. Lo usan el empacado automático
% y el modo juego.
%---------------------------------------------------------------------------%

:- module reglas.
:- interface.

:- import_module list.
:- import_module tipos.

% Revisa las reglas en orden (R1 a R3, R4, R5, R6 y R7) para colocar el
% producto encima de la bolsa. Regresa valido si se cumplen todas, o
% invalido con el motivo de la primera que no se cumple.

:- pred verificar(capacidad::in, producto::in, list(producto)::in,
    veredicto::out) is det. % det, indica que siempre da una sola respuesta.

%---------------------------------------------------------------------------%

:- implementation.

:- import_module int.
:- import_module string.

%---------------------------------------------------------------------------%
% Compatibilidad (R1, R2 y R3)
%---------------------------------------------------------------------------%

% Categorías que se comen.

:- pred alimento(categoria::in) is semidet.

alimento(comida_lista).
alimento(frutas_verduras).
alimento(carnes_crudas).
alimento(frios).
alimento(abarrotes).

% Categorías que no pueden compartir bolsa, tal como las enuncian las reglas.

:- pred incomp(categoria::in, categoria::in) is semidet.

incomp(limpieza, Categoria) :-              % R1
    alimento(Categoria).
incomp(carnes_crudas, comida_lista).        % R2
incomp(carnes_crudas, frutas_verduras).
incomp(frios, Categoria) :-                 % R3
    Categoria \= frios.

% Igual que incomp, pero en cualquiera de los dos sentidos. Se definió aparte
% para que incomp no se llame a sí mismo y la búsqueda no se cicle.

:- pred no_juntas(categoria::in, categoria::in) is semidet.

no_juntas(A, B) :-
    ( incomp(A, B)
    ; incomp(B, A)
    ).

% Primer producto de la bolsa con el que el producto no puede ir.
% Falla si el producto es compatible con toda la bolsa.

:- pred primer_incompatible(producto::in, list(producto)::in, producto::out)
    is semidet.

primer_incompatible(Producto, [Otro | Otros], Culpable) :-
    ( if no_juntas(Producto ^ categoria, Otro ^ categoria) then
        Culpable = Otro
    else
        primer_incompatible(Producto, Otros, Culpable)
    ).

%---------------------------------------------------------------------------%
% Acomodo (R4 y R5)
%---------------------------------------------------------------------------%

% R4: el producto puede ir encima del de abajo si es frágil o si el de abajo
% no lo es. Basta revisar el último producto de la bolsa, porque encima de un
% producto frágil solo puede haber otros frágiles.

:- pred puede_encima(producto::in, producto::in) is semidet.

puede_encima(Producto, Abajo) :-
    ( es_fragil(Producto)
    ; not es_fragil(Abajo)
    ).

% R5: si ninguno de los dos es frágil, el de arriba no pesa más que el de abajo.

:- pred orden_ok(producto::in, producto::in) is semidet.

orden_ok(Producto, Abajo) :-
    ( es_fragil(Producto)
    ; es_fragil(Abajo)
    ; Producto ^ peso =< Abajo ^ peso
    ).

%---------------------------------------------------------------------------%
% Capacidad (R6 y R7)
%---------------------------------------------------------------------------%

% R6: al agregar el producto no se rebasa el peso máximo de la bolsa.

:- pred cabe_peso(capacidad::in, producto::in, list(producto)::in) is semidet.

cabe_peso(Capacidad, Producto, Contenido) :-
    peso_total(Contenido) + Producto ^ peso =< Capacidad ^ peso_max.

% R7: en la bolsa cabe un producto más.

:- pred cabe_cant(capacidad::in, list(producto)::in) is semidet.

cabe_cant(Capacidad, Contenido) :-
    list.length(Contenido) + 1 =< Capacidad ^ productos_max.

%---------------------------------------------------------------------------%
% Verificación
%---------------------------------------------------------------------------%

% La primera condición que se cumple decide el veredicto. list.last obtiene
% el producto de hasta arriba de la bolsa; si la bolsa está vacía falla, y en
% ese caso R4 y R5 no se revisan.

verificar(Capacidad, Producto, Contenido, Veredicto) :-
    ( if
        primer_incompatible(Producto, Contenido, Otro)
    then
        Veredicto = invalido(motivo_compatibilidad(Producto, Otro))
    else if
        list.last(Contenido, Tope),
        not puede_encima(Producto, Tope)
    then
        Veredicto = invalido(string.format(
            "R4: \"%s\" no es frágil y no puede quedar encima de \"%s\", " ++
            "que sí lo es.",
            [s(Producto ^ nombre), s(Tope ^ nombre)]))
    else if
        list.last(Contenido, Debajo),
        not orden_ok(Producto, Debajo)
    then
        Veredicto = invalido(string.format(
            "R5: \"%s\" (%d g) pesa más que \"%s\" (%d g), que quedaría " ++
            "debajo; lo pesado va abajo.",
            [s(Producto ^ nombre), i(Producto ^ peso),
             s(Debajo ^ nombre), i(Debajo ^ peso)]))
    else if
        not cabe_peso(Capacidad, Producto, Contenido)
    then
        Veredicto = invalido(string.format(
            "R6: la bolsa quedaría con %d g y su límite es de %d g.",
            [i(peso_total(Contenido) + Producto ^ peso),
             i(Capacidad ^ peso_max)]))
    else if
        not cabe_cant(Capacidad, Contenido)
    then
        Veredicto = invalido(string.format(
            "R7: la bolsa ya tiene %d productos y el máximo es de %d.",
            [i(list.length(Contenido)), i(Capacidad ^ productos_max)]))
    else
        Veredicto = valido
    ).

% Mensaje para R1 a R3 con los dos productos que no pueden ir juntos.

:- func motivo_compatibilidad(producto, producto) = string.

motivo_compatibilidad(Producto, Otro) = Motivo :-
    CatP = Producto ^ categoria,
    CatO = Otro ^ categoria,
    regla_compatibilidad(CatP, CatO, Regla, Explicacion),
    Motivo = string.format("%s: \"%s\" (%s) no puede ir con \"%s\" (%s); %s.",
        [s(Regla), s(Producto ^ nombre), s(nombre_categoria(CatP)),
         s(Otro ^ nombre), s(nombre_categoria(CatO)), s(Explicacion)]).

% Regla de compatibilidad que explica por qué las dos categorías no van juntas.

:- pred regla_compatibilidad(categoria::in, categoria::in,
    string::out, string::out) is det.

regla_compatibilidad(A, B, Regla, Explicacion) :-
    ( if ( A = limpieza ; B = limpieza ) then
        Regla = "R1",
        Explicacion = "los productos de limpieza no van con alimentos"
    else if ( A = frios ; B = frios ) then
        Regla = "R3",
        Explicacion = "los fríos van en una bolsa aparte"
    else
        Regla = "R2",
        Explicacion = "las carnes crudas no van con comida lista " ++
            "ni con frutas y verduras"
    ).

%---------------------------------------------------------------------------%
:- end_module reglas.
%---------------------------------------------------------------------------%
