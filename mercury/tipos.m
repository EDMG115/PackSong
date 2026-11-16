%---------------------------------------------------------------------------%
% Tipos de datos que comparte todo el motor, la categoría, fragilidad,
% producto, capacidad, bolsa, la consulta que llega desde Java y el
% veredicto del modo juego. También unas funciones auxiliares
% pequeñas sobre esos tipos.
%---------------------------------------------------------------------------%

:- module tipos.
:- interface.

:- import_module list.

%---------------------------------------------------------------------------%
% Producto
%---------------------------------------------------------------------------%

% Son el nombre de las categorias definidas para el programa
:- type categoria
    --->    limpieza
    ;       comida_lista
    ;       frutas_verduras
    ;       carnes_crudas
    ;       frios
    ;       abarrotes.

% Para la fragilidad en lugar de usar un booleano, se prefirio usar de esta forma
% principalmente para que en la GUI se vea mas estetico, en lugar de true o false.
:- type fragil
    --->    si
    ;       no.

% Estructura donde se guardan los productos

:- type producto
    --->    producto(
                nombre      :: string,
                categoria   :: categoria,
                peso        :: int,         % gramos
                fragil      :: fragil
            ).

% Nota: Se ven dos veces producto, el primer "type producto" se usa para definir el datos
% el segundo producto, es el constructor de dicho dato.

%---------------------------------------------------------------------------%
% Bolsa
%---------------------------------------------------------------------------%


% Tipo de dato donde se definen los límites de la bolsa. 
% Todas las bolsas de una compra comparten la misma capacidad.
    
:- type capacidad
    --->    capacidad(
                peso_max        :: int,     % gramos
                productos_max   :: int
            ).

% Bolsa ya empacada. El contenido va de abajo hacia arriba: el primer
% elemento de la lista es el producto del fondo. El peso y la cantidad
% no se guardan: se calculan a partir del contenido cuando se requieren.

:- type bolsa
    --->    bolsa(
                numero      :: int,
                contenido   :: list(producto)
            ).

%---------------------------------------------------------------------------%
% Datos para comunicación con la GUI
%---------------------------------------------------------------------------%

%   Si Mercury recibe: capacidad(PesoMax, ProductosMax).
%   Entonces es empacado automático. Después vienen los Productos
%   Por otro lado si recibe: verificar(Capacidad, Producto, ContenidoDeLaBolsa).
%   Entonces es el modo juego y verifica si es correcto el empacado.

:- type consulta
    --->    capacidad(int, int)
    ;       verificar(capacidad, producto, list(producto)).

% Respuesta del modo juego (revisión de datos).

:- type veredicto
    --->    valido
    ;       invalido(string).       % Se agrega el motivo por el que dio error

%---------------------------------------------------------------------------%
% Funciones auxiliares
%---------------------------------------------------------------------------%

% Nombre legible de una categoría, para los mensajes.

:- func nombre_categoria(categoria) = string.

% es_fragil(P): el producto P es frágil.

:- pred es_fragil(producto::in) is semidet. % semidet, indica que nunca da varias respuestas.

% Suma de los pesos de una lista de productos.
    
:- func peso_total(list(producto)) = int.

%---------------------------------------------------------------------------%

:- implementation.

:- import_module int.

%---------------------------------------------------------------------------%

% Definición del texto por categoria

nombre_categoria(limpieza) = "limpieza".
nombre_categoria(comida_lista) = "comida lista".
nombre_categoria(frutas_verduras) = "frutas y verduras".
nombre_categoria(carnes_crudas) = "carnes crudas".
nombre_categoria(frios) = "fríos".
nombre_categoria(abarrotes) = "abarrotes".

% Definición de la fragilidad del producto

es_fragil(Producto) :-
    Producto ^ fragil = si.

% foldl recorre la lista acumulando, se utilizo para sumar los pesos 
peso_total(Productos) = list.foldl(sumar_peso, Productos, 0).

:- func sumar_peso(producto, int) = int.

sumar_peso(Producto, Acumulado) = Acumulado + Producto ^ peso.

%---------------------------------------------------------------------------%
:- end_module tipos.
%---------------------------------------------------------------------------%
