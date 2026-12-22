# API que usa la app de cliente

El contrato está en `DeliFast_Backend/docs/api/openapi.yaml` (**v0.20.0**), que es la fuente de
verdad. La app lo sigue en `data/remote/DeliFastApi.kt` y los modelos en `domain/model/Modelos.kt`.

| Método | Ruta | Sesión | Esquema | RF |
|---|---|---|---|---|
| GET | `/me` | sí | `Perfil` | RF-04 |
| GET | `/localidades` | no | `Localidad[]` | RF-01 |
| GET | `/negocios?localidadId=` | no | `NegocioCliente[]` (abiertos primero) | RF-05 |
| GET | `/negocios/{id}/carta` | no | `CartaCliente` (sin categorías vacías) | RF-06 |
| GET/POST | `/me/direcciones` | sí | `Direccion[]` / `DatosDireccion` → `Direccion` | RF-04 |
| PUT/DELETE | `/me/direcciones/{id}` | sí | `DatosDireccion` → `Direccion` / 204 | RF-04 |
| POST | `/pedidos` | sí | `NuevoPedido` → `PedidoCliente` (201) | RF-08 |
| GET | `/pedidos` | sí | `PedidoCliente[]` | RF-10 |
| GET | `/pedidos/{id}` | sí | `PedidoCliente` con `historial` | RF-09 |
| GET/POST | `/pedidos/{id}/incidencias` | sí | `IncidenciaCliente[]` / `{tipo, descripcion?}` → `IncidenciaCliente` (201) | RF-12 |

## Reglas que también aplica el simulador

`data/mock/RepositoriosSimulados.kt` copia las reglas del backend para que la app se comporte
igual sin API (y tiene tests en `PedidosSimuladoTest`):

- `POST /pedidos` → 422 si el local está cerrado, el pedido no llega al mínimo, un producto está
  agotado o no es de la carta, la dirección no es del cliente o es de otra localidad, o el cliente
  no tiene teléfono en su perfil. Las líneas repetidas se suman (máx. 50 unidades). El backend
  calcula precios y totales y copia la dirección como `calle, CP Localidad (indicaciones)`.
- Ingredientes y extras (v0.19.0): cada producto de la carta trae `ingredientes` (de base, se
  quitan gratis) y `extras` (`precio`, `disponible`). Cada línea de `NuevoPedido` admite `sin` y
  `extras` (ids). 422 si se quita algo que el producto no lleva, se pide un extra que no ofrece o
  está agotado. Se suman solo las líneas con el mismo producto y los mismos cambios; el máximo de
  50 unidades es por producto. `precioUnitario` = precio del producto + extras, y cada línea del
  pedido trae `modificaciones` (`SIN`/`EXTRA`, nombre, precio). En el carrito, dos líneas son la
  misma si coinciden producto, nota, lo quitado y los extras.
- Grupos de opciones (v0.20.0): cada producto trae `grupos` (`id`, `nombre`, `minimo`, `maximo`,
  `gratis`, `opciones` con `ingredienteId`, `nombre`, `suplemento`, `disponible`), en el orden en
  que se muestran. Con `maximo` 1 se pinta como círculos (05d); si no, casillas. Cada línea de
  `NuevoPedido` admite `opciones: [{grupoId, ingredienteIds}]`; 422 si falta un grupo obligatorio,
  se pasa del máximo, la opción no es del grupo o está agotada. Las `gratis` más caras de cada
  grupo no pagan su suplemento. Lo elegido llega en `modificaciones` con tipo `OPCION` y `grupo`,
  antes que SIN y EXTRA, y se muestra como "Carne: Pollo". La app lee con `coerceInputValues`: un
  tipo de modificación desconocido pasa a `DESCONOCIDO` y no se muestra. El "+" de la carta abre
  el detalle si el producto tiene un grupo obligatorio.
- `tiempoEstimadoMin` es nulo hasta que el negocio acepta el pedido.
- `lineas[].productoId` puede ser nulo si el producto se borró después.
- `POST /pedidos/{id}/incidencias` → 422 si el tipo es del repartidor (`CLIENTE_AUSENTE`,
  `DIRECCION_INCORRECTA`) o el pedido está ENTREGADO (v0.18.0), RECHAZADO o CANCELADO, sin guardar nada. Sin descripción, se guarda el
  nombre del tipo. `GET` solo devuelve las del propio cliente, de la más antigua a la más reciente.
- `DatosDireccion`: alias 1-40, calle 1-200, código postal de 5 dígitos, indicaciones hasta 200.

## Diferencias con Figma

- Figma no tiene pantallas de incidencias. "Comunicar incidencia" sigue el estilo de los
  formularios 09/10 y se abre desde el seguimiento ("¿Algún problema con el pedido?"), donde
  también salen las incidencias con su estado y la respuesta del local (se refrescan cada 15 s
  mientras alguna no esté resuelta).

- Figma muestra tipo de cocina (chips de Inicio), valoración y tiempo de entrega, que no están en
  la base de datos ni en el contrato. En el modelo son opcionales: con la API real no se pintan; el
  simulador sí los rellena.
- La pantalla de producto tiene "Nota para el local" por producto, pero el pedido tiene una sola
  `nota`. La app las junta ("Hamburguesa clásica: sin cebolla").
- El seguimiento consulta `GET /pedidos/{id}` cada 10 s. Cuando se monte Supabase Realtime
  (issue #7) se cambia `ApiPedidosRepository.seguirPedido` sin tocar la pantalla.
