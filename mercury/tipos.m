%---------------------------------------------------------------------------%
% vim: ft=mercury ts=4 sw=4 et
%---------------------------------------------------------------------------%
%
% Archivo:   tipos.m
% Proyecto:  PackSong - Empacador de productos ("cerillito") en Mercury
% Materia:   Programación Lógica y Funcional
%
% QUÉ:  Tipos de datos que comparte todo el motor: categoría, fragilidad,
%       producto, capacidad, bolsa, la consulta que llega desde Java y el
%       veredicto del modo juego. También unas funciones auxiliares
%       pequeñas sobre esos tipos.
%
% POR QUÉ: Mercury tiene tipos estáticos y fuertes. Declarar los tipos en un
%       módulo aparte permite que los demás módulos (reglas, empacador y el
%       programa principal) los importen sin depender entre sí, y que el
%       compilador revise que todos usen los mismos datos.
%
% PARA QUÉ: Los nombres de los constructores (limpieza, frios, si, no,
%       producto/4, capacidad/2, ...) son exactamente los que escribe la
%       interfaz de Java. Así io.read/3 puede convertir el texto recibido en
%       valores de estos tipos sin programar un analizador propio.
%
%---------------------------------------------------------------------------%

:- module tipos.
:- interface.

:- import_module list.

%---------------------------------------------------------------------------%
% Producto
%---------------------------------------------------------------------------%

    % Las seis categorías de la tabla 2 de la documentación.
    % Es un tipo enumerado: el compilador obliga a tratar los seis casos
    % (o a fallar explícitamente) en cada predicado que los distinga.
    %
:- type categoria
    --->    limpieza
    ;       comida_lista
    ;       frutas_verduras
    ;       carnes_crudas
    ;       frios
    ;       abarrotes.

    % Fragilidad. Se usa un tipo propio en lugar de bool para que el texto
    % que llega desde Java ("si" / "no") sea legible y en español.
    %
:- type fragil
    --->    si
    ;       no.

    % Producto capturado. Los campos con nombre (nombre ::, peso ::, ...)
    % generan funciones de acceso: Producto ^ peso devuelve el peso.
    %
:- type producto
    --->    producto(
                nombre      :: string,
                categoria   :: categoria,
                peso        :: int,         % gramos
                fragil      :: fragil
            ).

%---------------------------------------------------------------------------%
% Bolsa
%---------------------------------------------------------------------------%

    % Límites de la bolsa (reglas R6 y R7). Todas las bolsas de una compra
    % comparten la misma capacidad.
    %
:- type capacidad
    --->    capacidad(
                peso_max        :: int,     % gramos
                productos_max   :: int
            ).

    % Bolsa ya empacada. El contenido va DE ABAJO HACIA ARRIBA: el primer
    % elemento de la lista es el producto del fondo. El peso y la cantidad
    % no se guardan: se calculan a partir del contenido cuando se necesitan,
    % así nunca pueden quedar desactualizados.
    %
:- type bolsa
    --->    bolsa(
                numero      :: int,
                contenido   :: list(producto)
            ).

%---------------------------------------------------------------------------%
% Protocolo con la interfaz
%---------------------------------------------------------------------------%

    % Primer término que el motor lee de su entrada estándar. Con él se
    % distingue el tipo de consulta:
    %
    %   capacidad(PesoMax, ProductosMax).
    %       Empacado automático. Después vienen los productos, uno por
    %       línea, hasta el fin de la entrada.
    %
    %   verificar(Capacidad, Producto, ContenidoDeLaBolsa).
    %       Modo juego: ¿puede ir Producto encima de esa bolsa?
    %
    % Nota: capacidad/2 también es el constructor del tipo capacidad.
    % Mercury permite repetir un constructor en tipos distintos; en cada
    % uso el tipo declarado del predicado decide cuál es.
    %
:- type consulta
    --->    capacidad(int, int)
    ;       verificar(capacidad, producto, list(producto)).

    % Respuesta del modo juego (y de la revisión de datos).
    %
:- type veredicto
    --->    valido
    ;       invalido(string).       % motivo: primera regla que no se cumple

%---------------------------------------------------------------------------%
% Funciones auxiliares
%---------------------------------------------------------------------------%

    % Nombre legible de una categoría, para los mensajes.
    %
:- func nombre_categoria(categoria) = string.

    % es_fragil(P): el producto P es frágil.
    % Es semidet: tiene éxito una vez o falla, nunca da varias respuestas.
    %
:- pred es_fragil(producto::in) is semidet.

    % Suma de los pesos de una lista de productos.
    %
:- func peso_total(list(producto)) = int.

%---------------------------------------------------------------------------%
%---------------------------------------------------------------------------%

:- implementation.

:- import_module int.

%---------------------------------------------------------------------------%

    % Una cláusula por constructor. El compilador comprueba que la función
    % esté definida para las seis categorías (determinismo det).
    %
nombre_categoria(limpieza) = "limpieza".
nombre_categoria(comida_lista) = "comida lista".
nombre_categoria(frutas_verduras) = "frutas y verduras".
nombre_categoria(carnes_crudas) = "carnes crudas".
nombre_categoria(frios) = "fríos".
nombre_categoria(abarrotes) = "abarrotes".

es_fragil(Producto) :-
    Producto ^ fragil = si.

    % foldl recorre la lista acumulando: es la versión funcional de un
    % ciclo "total := total + peso".
    %
peso_total(Productos) = list.foldl(sumar_peso, Productos, 0).

:- func sumar_peso(producto, int) = int.

sumar_peso(Producto, Acumulado) = Acumulado + Producto ^ peso.

%---------------------------------------------------------------------------%
:- end_module tipos.
%---------------------------------------------------------------------------%
