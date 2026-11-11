%---------------------------------------------------------------------------%
% vim: ft=mercury ts=4 sw=4 et
%---------------------------------------------------------------------------%
%
% Archivo:   reglas.m
% Proyecto:  PackSong - Empacador de productos ("cerillito") en Mercury
%
% QUÉ:  Las restricciones R1 a R7 escritas como hechos y reglas, y el
%       predicado verificar/4, que dice si un producto puede ir encima de
%       una bolsa y, si no, cuál es la primera regla que no se cumple.
%
% POR QUÉ: Cada regla de este módulo es la traducción directa de una
%       cláusula de Horn obtenida al pasar las restricciones a forma
%       clausal (sección "Formalización lógica" de la documentación
%       técnica). Así el código se puede leer junto con la lógica.
%
% PARA QUÉ: Es la ÚNICA definición de las reglas en todo el sistema. La
%       usan el empacado automático (empacador.m) y el modo juego (consulta
%       verificar desde Java). La interfaz de Java no repite ninguna regla.
%
% Notación de las reglas (ver documentación):
%   R1  Limpieza no va con ningún alimento.
%   R2  Carnes crudas no van con comida lista ni con frutas y verduras.
%   R3  Los fríos van en bolsa aparte (solo con otros fríos).
%   R4  Nada encima de un frágil, salvo otro frágil.
%   R5  No frágiles de mayor a menor peso, de abajo hacia arriba.
%   R6  No rebasar el peso máximo de la bolsa.
%   R7  No rebasar la cantidad máxima de productos.
%
%---------------------------------------------------------------------------%

:- module reglas.
:- interface.

:- import_module list.
:- import_module tipos.

%---------------------------------------------------------------------------%
% Reglas de compatibilidad (R1, R2, R3)
%---------------------------------------------------------------------------%

    % es_alimento(C): la categoría C es algo que se come.
    %
:- pred es_alimento(categoria::in) is semidet.

    % incompatible(A, B): las categorías A y B no pueden compartir bolsa.
    % Es la relación "tal como se escribe" en las reglas, en una sola
    % dirección.
    %
:- pred incompatible(categoria::in, categoria::in) is semidet.

    % no_van_juntas(A, B): cierre simétrico de incompatible/2.
    %
:- pred no_van_juntas(categoria::in, categoria::in) is semidet.

    % compatible_con_bolsa(P, Contenido): P no es incompatible con ningún
    % producto de la bolsa. Es la fórmula con cuantificador universal:
    %   para todo Q, si Q está en la bolsa entonces P y Q van juntos.
    %
:- pred compatible_con_bolsa(producto::in, list(producto)::in) is semidet.

    % primer_incompatible(P, Contenido, Q): Q es el primer producto de la
    % bolsa con el que P no puede ir. Es la "función de Skolem" que aparece
    % al pasar compatible_con_bolsa a forma clausal: entrega el testigo
    % que hace falsa la fórmula universal (sirve para el mensaje).
    %
:- pred primer_incompatible(producto::in, list(producto)::in, producto::out)
    is semidet.

%---------------------------------------------------------------------------%
% Reglas de acomodo (R4, R5)
%---------------------------------------------------------------------------%

    % puede_ir_encima(P, Abajo): R4. P puede quedar encima de Abajo.
    %
:- pred puede_ir_encima(producto::in, producto::in) is semidet.

    % respeta_orden_de_peso(P, Abajo): R5. Si ninguno es frágil, P no pesa
    % más que Abajo.
    %
:- pred respeta_orden_de_peso(producto::in, producto::in) is semidet.

%---------------------------------------------------------------------------%
% Reglas de capacidad (R6, R7)
%---------------------------------------------------------------------------%

    % respeta_peso(Cap, P, Contenido): R6. Al agregar P no se rebasa el
    % peso máximo.
    %
:- pred respeta_peso(capacidad::in, producto::in, list(producto)::in)
    is semidet.

    % respeta_cantidad(Cap, Contenido): R7. Cabe un producto más.
    %
:- pred respeta_cantidad(capacidad::in, list(producto)::in) is semidet.

%---------------------------------------------------------------------------%
% Comprobación completa
%---------------------------------------------------------------------------%

    % verificar(Cap, P, Contenido, Veredicto):
    % Revisa, en este orden, R1-R3, R4, R5, R6 y R7 para colocar P encima
    % de la bolsa cuyo contenido (de abajo hacia arriba) es Contenido.
    % Veredicto = valido si se cumplen todas, o invalido(Motivo) con la
    % primera que falla.
    %
    % Es det: SIEMPRE devuelve exactamente una respuesta.
    %
:- pred verificar(capacidad::in, producto::in, list(producto)::in,
    veredicto::out) is det.

%---------------------------------------------------------------------------%
%---------------------------------------------------------------------------%

:- implementation.

:- import_module int.
:- import_module string.

%---------------------------------------------------------------------------%
% Compatibilidad
%---------------------------------------------------------------------------%

    % Hechos: cinco de las seis categorías son alimentos.
    % Forma clausal:  {Alimento(comida_lista)}, {Alimento(frutas_verduras)},
    % {Alimento(carnes_crudas)}, {Alimento(frios)}, {Alimento(abarrotes)}.
    %
es_alimento(comida_lista).
es_alimento(frutas_verduras).
es_alimento(carnes_crudas).
es_alimento(frios).
es_alimento(abarrotes).

    % R1.  ∀c (Alimento(c) → Incomp(limpieza, c))
    %      Cláusula: {¬Alimento(c), Incomp(limpieza, c)}
    %      Horn:     Incomp(limpieza, c) ← Alimento(c)
    %
incompatible(limpieza, Categoria) :-
    es_alimento(Categoria).

    % R2.  Dos hechos (cláusulas unitarias positivas).
    %
incompatible(carnes_crudas, comida_lista).
incompatible(carnes_crudas, frutas_verduras).

    % R3.  ∀c (c ≠ frios → Incomp(frios, c))
    %      Cláusula: {c = frios, Incomp(frios, c)}  <- DOS literales
    %      positivos: NO es cláusula de Horn. Se reescribe con negación
    %      como fallo:  Incomp(frios, c) ← no (c = frios).
    %      En Mercury la negación es segura porque Categoria ya está
    %      ligada (modo in) cuando se evalúa.
    %
incompatible(frios, Categoria) :-
    Categoria \= frios.

    % Simetría: ∀a ∀b (Incomp(a, b) → Incomp(b, a)).
    % Escrita como regla recursiva (incompatible(A, B) :- incompatible(B, A))
    % causaría un ciclo infinito en un evaluador de arriba hacia abajo, y
    % Mercury la rechazaría por determinismo. Por eso se define un
    % predicado nuevo, no_van_juntas/2, con dos cláusulas no recursivas:
    %   NoJuntas(a, b) ← Incomp(a, b)
    %   NoJuntas(a, b) ← Incomp(b, a)
    %
no_van_juntas(A, B) :-
    (
        incompatible(A, B)
    ;
        incompatible(B, A)
    ).

    % ∀q (En(q, bolsa) → ¬NoJuntas(cat(p), cat(q)))
    % Mercury permite escribir el cuantificador universal y la implicación
    % tal como en la lógica: all [Vars] (Antecedente => Consecuente).
    %
compatible_con_bolsa(Producto, Contenido) :-
    all [Otro] (
        list.member(Otro, Contenido)
    =>
        not no_van_juntas(Producto ^ categoria, Otro ^ categoria)
    ).

primer_incompatible(Producto, [Otro | Otros], Culpable) :-
    ( if no_van_juntas(Producto ^ categoria, Otro ^ categoria) then
        Culpable = Otro
    else
        primer_incompatible(Producto, Otros, Culpable)
    ).

%---------------------------------------------------------------------------%
% Acomodo
%---------------------------------------------------------------------------%

    % R4.  ∀p ∀q (Sobre(p, q) ∧ Fragil(q) → Fragil(p))
    %      Cláusula: {¬Sobre(p,q), ¬Fragil(q), Fragil(p)}  (Horn)
    %      Como restricción para un movimiento: P puede ir sobre Abajo si
    %      P es frágil o Abajo no lo es.
    %
    % Basta revisar el producto de hasta arriba (Abajo). Invariante: en una
    % bolsa válida, todo lo que está encima de un frágil es frágil. Si el
    % tope NO es frágil, entonces no hay ningún frágil en la bolsa (el tope
    % estaría encima de él), y P puede ir. Si el tope SÍ es frágil, P debe
    % serlo también. En ambos casos la bolsa sigue cumpliendo el invariante.
    %
puede_ir_encima(Producto, Abajo) :-
    (
        es_fragil(Producto)
    ;
        not es_fragil(Abajo)
    ).

    % R5.  ∀p ∀q (Sobre(p,q) ∧ ¬Fragil(p) ∧ ¬Fragil(q) → peso(p) ≤ peso(q))
    %      Cláusula: {¬Sobre(p,q), Fragil(p), Fragil(q), peso(p) ≤ peso(q)}
    %      Tiene TRES literales positivos (no es Horn). En Mercury se
    %      escribe directamente como la disyunción de esos literales.
    %
respeta_orden_de_peso(Producto, Abajo) :-
    (
        es_fragil(Producto)
    ;
        es_fragil(Abajo)
    ;
        Producto ^ peso =< Abajo ^ peso
    ).

%---------------------------------------------------------------------------%
% Capacidad
%---------------------------------------------------------------------------%

    % R6.  Cabe(p, b) ← PesoTotal(b) + peso(p) ≤ peso_max
    %
respeta_peso(Capacidad, Producto, Contenido) :-
    peso_total(Contenido) + Producto ^ peso =< Capacidad ^ peso_max.

    % R7.  Cabe(p, b) ← Cantidad(b) + 1 ≤ productos_max
    %
respeta_cantidad(Capacidad, Contenido) :-
    list.length(Contenido) + 1 =< Capacidad ^ productos_max.

%---------------------------------------------------------------------------%
% Comprobación completa
%---------------------------------------------------------------------------%

    % Cadena de if-then-else: la primera condición que se cumple decide el
    % veredicto. El orden es el de la sección 6.2 de la documentación.
    % list.last/2 obtiene el producto de hasta arriba (el que quedaría
    % debajo del nuevo); falla si la bolsa está vacía, y en ese caso R4 y
    % R5 no aplican.
    %
verificar(Capacidad, Producto, Contenido, Veredicto) :-
    ( if
        not compatible_con_bolsa(Producto, Contenido),
        primer_incompatible(Producto, Contenido, Otro)
    then
        Veredicto = invalido(motivo_compatibilidad(Producto, Otro))
    else if
        list.last(Contenido, Tope),
        not puede_ir_encima(Producto, Tope)
    then
        Veredicto = invalido(string.format(
            "R4: \"%s\" no es frágil y no puede quedar encima de \"%s\", " ++
            "que sí lo es.",
            [s(Producto ^ nombre), s(Tope ^ nombre)]))
    else if
        list.last(Contenido, Debajo),
        not respeta_orden_de_peso(Producto, Debajo)
    then
        Veredicto = invalido(string.format(
            "R5: \"%s\" (%d g) pesa más que \"%s\" (%d g), que quedaría " ++
            "debajo; lo pesado va abajo.",
            [s(Producto ^ nombre), i(Producto ^ peso),
             s(Debajo ^ nombre), i(Debajo ^ peso)]))
    else if
        not respeta_peso(Capacidad, Producto, Contenido)
    then
        Veredicto = invalido(string.format(
            "R6: la bolsa quedaría con %d g y su límite es de %d g.",
            [i(peso_total(Contenido) + Producto ^ peso),
             i(Capacidad ^ peso_max)]))
    else if
        not respeta_cantidad(Capacidad, Contenido)
    then
        Veredicto = invalido(string.format(
            "R7: la bolsa ya tiene %d productos y el máximo es de %d.",
            [i(list.length(Contenido)), i(Capacidad ^ productos_max)]))
    else
        Veredicto = valido
    ).

    % Mensaje para R1-R3 con los dos productos que chocan.
    %
:- func motivo_compatibilidad(producto, producto) = string.

motivo_compatibilidad(Producto, Otro) = Motivo :-
    CatP = Producto ^ categoria,
    CatO = Otro ^ categoria,
    regla_de_compatibilidad(CatP, CatO, Regla, Explicacion),
    Motivo = string.format("%s: \"%s\" (%s) no puede ir con \"%s\" (%s); %s.",
        [s(Regla), s(Producto ^ nombre), s(nombre_categoria(CatP)),
         s(Otro ^ nombre), s(nombre_categoria(CatO)), s(Explicacion)]).

    % Cuál de las tres reglas de compatibilidad explica el choque.
    %
:- pred regla_de_compatibilidad(categoria::in, categoria::in,
    string::out, string::out) is det.

regla_de_compatibilidad(A, B, Regla, Explicacion) :-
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
