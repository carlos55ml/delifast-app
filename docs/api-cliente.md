# Endpoints que necesita la app de cliente

El contrato REST compartido está en `DeliFast_Web/docs/api/openapi.yaml`. Hoy solo cubre la zona
de administración más `/me` y `/localidades`. La app de cliente necesita además los endpoints de
abajo. Mientras no existan, la app funciona con datos simulados (`API_MOCK=true`).

Esta es la **propuesta** que sigue la app (`data/remote/DeliFastApi.kt`); cuando se pase al
`openapi.yaml` se pueden ajustar nombres y la app se cambia en un solo sitio.

Todos con `Authorization: Bearer <JWT de Supabase>` y rol `CLIENTE`. JSON en camelCase,
importes con 2 decimales y fechas ISO 8601, como el resto del contrato.

| Método | Ruta | Devuelve | RF |
|---|---|---|---|
| GET | `/negocios?localidadId={id}` | `Negocio[]` activos de la localidad, con `abierto` | RF-05 |
| GET | `/negocios/{id}/carta` | `Carta` = `{ negocio, categorias: [{ id, nombre, productos[] }] }` ordenadas | RF-06 |
| GET | `/me/direcciones` | `Direccion[]` del cliente | RF-04 |
| POST | `/pedidos` | Crea el pedido y devuelve `Pedido` (201) | RF-08 |
| GET | `/pedidos` | `Pedido[]` del cliente, del más reciente al más antiguo | RF-10 |
| GET | `/pedidos/{id}` | `Pedido` con `historial` de cambios de estado | RF-09 |

## Esquemas (resumen)

Los tipos exactos están en `app/src/main/java/dev/carlosmoran/delifast/domain/model/Modelos.kt`.

- **Negocio**: `id, nombre, descripcion?, direccion, telefono, localidad, logoUrl?, gastosEnvio,
  pedidoMinimo, abierto`. Opcionales que salen en Figma pero no están en la V1:
  `tipoCocina?, valoracion?, numValoraciones?, tiempoEntregaMin?, tiempoEntregaMax?`. Si no se
  mandan, la app no los pinta.
- **Producto**: `id, nombre, descripcion?, precio, fotoUrl?, disponible` (los inactivos no se envían).
- **Direccion**: `id, alias, calle, codigoPostal, localidad, indicaciones?, predeterminada`.
- **NuevoPedido** (cuerpo del POST): `negocioId, direccionId, metodoPago (EFECTIVO|TARJETA), nota?,
  lineas: [{ productoId, cantidad }]`. El backend calcula precios, subtotal, envío y total; copia la
  dirección y el teléfono del cliente. Errores 422 esperables: local cerrado, por debajo del mínimo,
  producto agotado, dirección de otra localidad.
- **Pedido**: `id, codigo, negocio { id, nombre }, estado, metodoPago, nota?, direccionEntrega,
  subtotal, gastosEnvio, total, tiempoEstimadoMin?, motivoRechazo?, fechaCreacion,
  lineas: [{ productoId?, nombreProducto, precioUnitario, cantidad }],
  historial: [{ estado, fecha }]`.

## Notas

- La pantalla de producto de Figma tiene "Nota para el local" por producto, pero la tabla `pedidos`
  tiene una sola `nota`. La app las junta en una ("Hamburguesa clásica: sin cebolla").
- El seguimiento consulta `GET /pedidos/{id}` cada 10 s. Cuando se monte Supabase Realtime
  (issue #7) se cambia `ApiPedidosRepository.seguirPedido` sin tocar la pantalla.
