'use strict';

// Dirección de la API. El front se abre con Live Server (http://127.0.0.1:5500),
// un origen distinto: por eso la API tiene configurado CORS.
const API = 'http://localhost:8080';

const moneda = new Intl.NumberFormat('es-AR', { style: 'currency', currency: 'ARS' });
const fechaHora = new Intl.DateTimeFormat('es-AR', { dateStyle: 'short', timeStyle: 'short' });

const $ = (id) => document.getElementById(id);

let categorias = [];
let productos = [];     // lo que muestra la tabla (con filtros aplicados)
let catalogo = [];      // todos los productos, para armar pedidos
let itemsPedido = [];   // [{ producto, cantidad }]

// ===================== Comunicación con la API =====================

/** Hace la petición y devuelve el JSON; si la API responde un error, lanza su mensaje. */
async function api(ruta, opciones = {}) {
  let respuesta;
  try {
    respuesta = await fetch(API + ruta, {
      ...opciones,
      headers: opciones.body ? { 'Content-Type': 'application/json' } : undefined,
    });
  } catch {
    throw new Error(`No se pudo conectar con la API en ${API}. ¿Está corriendo?`);
  }
  if (respuesta.status === 204) {
    return null;
  }
  const cuerpo = await respuesta.json().catch(() => null);
  if (!respuesta.ok) {
    throw new Error(mensajeDeError(cuerpo, respuesta.status));
  }
  return cuerpo;
}

// Orden en que se muestran los errores por campo: el mismo del formulario.
const ORDEN_CAMPOS = ['nombre', 'precio', 'stock', 'categoriaId', 'items'];
const posicion = (campo) => {
  const indice = ORDEN_CAMPOS.findIndex((nombre) => campo.startsWith(nombre));
  return indice === -1 ? ORDEN_CAMPOS.length : indice;
};

/** Arma el mensaje a partir del Problem Details de la API (detail y errores por campo). */
function mensajeDeError(problema, estado) {
  if (!problema) {
    return `Error ${estado}`;
  }
  const errores = Object.entries(problema.errores ?? {})
    .sort(([a], [b]) => posicion(a) - posicion(b))
    .map(([, mensaje]) => mensaje);
  return errores.length ? errores.join(' · ') : (problema.detail ?? `Error ${estado}`);
}

// ===================== Utilidades =====================

let temporizadorMensaje;

function mostrarMensaje(texto, tipo = 'exito') {
  const mensaje = $('mensaje');
  mensaje.textContent = texto;
  mensaje.className = `mensaje ${tipo}`;
  mensaje.hidden = false;
  clearTimeout(temporizadorMensaje);
  temporizadorMensaje = setTimeout(() => { mensaje.hidden = true; }, 6000);
}

const mostrarError = (error) => mostrarMensaje(error.message, 'error');

/** Evita que un texto con < o & se interprete como HTML al insertarlo en la página. */
function escapar(texto) {
  const div = document.createElement('div');
  div.textContent = texto;
  return div.innerHTML;
}

/** Minúsculas y sin acentos, para comparar igual que la base de datos. */
const normalizar = (texto) => texto.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();

const numeroONull = (valor) => (valor === '' ? null : Number(valor));

// ===================== Carga de datos =====================

async function cargarCategorias() {
  categorias = await api('/categorias');
  const opciones = categorias
    .map((c) => `<option value="${c.id}">${escapar(c.nombre)}</option>`)
    .join('');
  $('categoria').innerHTML = `<option value="">Elegí una categoría</option>${opciones}`;
  $('filtro-categoria').innerHTML = `<option value="">Todas las categorías</option>${opciones}`;
}

async function cargarProductos() {
  const texto = $('buscar').value.trim();
  const idCategoria = $('filtro-categoria').value;

  if (idCategoria) {
    const categoria = categorias.find((c) => String(c.id) === idCategoria);
    productos = await api(`/productos/categoria/${encodeURIComponent(categoria.nombre)}`);
    if (texto) {
      productos = productos.filter((p) => normalizar(p.nombre).includes(normalizar(texto)));
    }
  } else {
    productos = await api(texto ? `/productos?nombre=${encodeURIComponent(texto)}` : '/productos');
  }
  mostrarProductos();
}

async function cargarCatalogo() {
  catalogo = await api('/productos');
  const opciones = catalogo
    .map((p) => `<option value="${p.id}" ${p.stock === 0 ? 'disabled' : ''}>`
      + `${escapar(p.nombre)} — ${moneda.format(p.precio)} (stock ${p.stock})</option>`)
    .join('');
  $('pedido-producto').innerHTML = `<option value="">Elegí un producto</option>${opciones}`;
}

async function cargarValorInventario() {
  const { valorInventario } = await api('/productos/valor-inventario');
  $('valor-inventario').textContent = moneda.format(valorInventario);
}

async function cargarPedidos() {
  mostrarPedidos(await api('/pedidos'));
}

async function refrescar() {
  await Promise.all([cargarProductos(), cargarCatalogo(), cargarValorInventario(), cargarPedidos()]);
}

// ===================== Productos =====================

function mostrarProductos() {
  const tabla = $('tabla-productos');
  if (!productos.length) {
    tabla.innerHTML = '<tr><td colspan="5" class="vacio">No hay productos para mostrar.</td></tr>';
    return;
  }
  tabla.innerHTML = productos.map((p) => `
    <tr>
      <td>${escapar(p.nombre)}</td>
      <td><span class="etiqueta">${escapar(p.categoria.nombre)}</span></td>
      <td class="num">${moneda.format(p.precio)}</td>
      <td class="num ${p.stock === 0 ? 'sin-stock' : ''}">${p.stock}</td>
      <td class="acciones">
        <button type="button" class="enlace" data-accion="editar" data-id="${p.id}">Editar</button>
        <button type="button" class="enlace peligro" data-accion="eliminar" data-id="${p.id}">Eliminar</button>
      </td>
    </tr>`).join('');
}

async function guardarProducto(evento) {
  evento.preventDefault();
  const id = $('producto-id').value;
  const datos = {
    nombre: $('nombre').value,
    precio: numeroONull($('precio').value),
    stock: numeroONull($('stock').value),
    categoriaId: numeroONull($('categoria').value),
  };
  try {
    await api(id ? `/productos/${id}` : '/productos', {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify(datos),
    });
    mostrarMensaje(id ? 'Producto actualizado.' : 'Producto creado.');
    limpiarFormulario();
    await refrescar();
  } catch (error) {
    mostrarError(error);
  }
}

function editarProducto(id) {
  const producto = productos.find((p) => p.id === id);
  $('producto-id').value = producto.id;
  $('nombre').value = producto.nombre;
  $('precio').value = producto.precio;
  $('stock').value = producto.stock;
  $('categoria').value = producto.categoria.id;
  $('titulo-formulario').textContent = `Editar producto #${producto.id}`;
  $('btn-cancelar-edicion').hidden = false;
  $('nombre').focus();
}

async function eliminarProducto(id) {
  const producto = productos.find((p) => p.id === id);
  if (!confirm(`¿Eliminar "${producto.nombre}"?`)) {
    return;
  }
  try {
    await api(`/productos/${id}`, { method: 'DELETE' });
    mostrarMensaje('Producto eliminado.');
    if ($('producto-id').value === String(id)) {
      limpiarFormulario();
    }
    await refrescar();
  } catch (error) {
    mostrarError(error);
  }
}

function limpiarFormulario() {
  $('form-producto').reset();
  $('producto-id').value = '';
  $('titulo-formulario').textContent = 'Nuevo producto';
  $('btn-cancelar-edicion').hidden = true;
}

// ===================== Pedidos =====================

function agregarItem(evento) {
  evento.preventDefault();
  const producto = catalogo.find((p) => String(p.id) === $('pedido-producto').value);
  const cantidad = Number($('pedido-cantidad').value);
  if (!producto) {
    mostrarMensaje('Elegí un producto para agregar.', 'error');
    return;
  }
  if (!Number.isInteger(cantidad) || cantidad <= 0) {
    mostrarMensaje('La cantidad debe ser un número entero mayor que cero.', 'error');
    return;
  }
  // La API no acepta el mismo producto dos veces: se suma a la cantidad ya agregada.
  const existente = itemsPedido.find((item) => item.producto.id === producto.id);
  if (existente) {
    existente.cantidad += cantidad;
  } else {
    itemsPedido.push({ producto, cantidad });
  }
  $('form-item').reset();
  mostrarItems();
}

function mostrarItems() {
  $('items-pedido').innerHTML = itemsPedido.map((item, indice) => `
    <li>
      <span>${item.cantidad} × ${escapar(item.producto.nombre)}</span>
      <span class="num">${moneda.format(item.producto.precio * item.cantidad)}</span>
      <button type="button" class="enlace peligro" data-indice="${indice}" aria-label="Quitar">Quitar</button>
    </li>`).join('');
  const total = itemsPedido.reduce((suma, item) => suma + item.producto.precio * item.cantidad, 0);
  $('total-pedido').textContent = itemsPedido.length ? moneda.format(total) : '—';
  $('btn-confirmar-pedido').disabled = itemsPedido.length === 0;
}

async function confirmarPedido() {
  const datos = {
    items: itemsPedido.map((item) => ({ productoId: item.producto.id, cantidad: item.cantidad })),
  };
  try {
    const pedido = await api('/pedidos', { method: 'POST', body: JSON.stringify(datos) });
    mostrarMensaje(`Pedido #${pedido.id} creado por ${moneda.format(pedido.total)}.`);
    itemsPedido = [];
    mostrarItems();
    await refrescar();
  } catch (error) {
    mostrarError(error);
  }
}

function mostrarPedidos(pedidos) {
  const lista = $('lista-pedidos');
  if (!pedidos.length) {
    lista.innerHTML = '<p class="vacio">Todavía no hay pedidos.</p>';
    return;
  }
  lista.innerHTML = pedidos.map((pedido) => `
    <article class="pedido ${pedido.estado === 'CANCELADO' ? 'cancelado' : ''}">
      <header>
        <strong>Pedido #${pedido.id}</strong>
        <span class="estado ${pedido.estado.toLowerCase()}">${pedido.estado === 'CANCELADO' ? 'Cancelado' : 'Confirmado'}</span>
        <time datetime="${pedido.fecha}">${fechaHora.format(new Date(pedido.fecha))}</time>
      </header>
      <ul>
        ${pedido.lineas.map((linea) => `
          <li>
            <span>${linea.cantidad} × ${escapar(linea.producto)}</span>
            <span class="num">${moneda.format(linea.subtotal)}</span>
          </li>`).join('')}
      </ul>
      <footer>
        <span>Total <strong>${moneda.format(pedido.total)}</strong></span>
        ${pedido.estado === 'CONFIRMADO'
          ? `<button type="button" class="enlace peligro" data-cancelar="${pedido.id}">Cancelar pedido</button>`
          : ''}
      </footer>
    </article>`).join('');
}

async function cancelarPedido(id) {
  if (!confirm(`¿Cancelar el pedido #${id}? El stock de sus productos se va a reponer.`)) {
    return;
  }
  try {
    await api(`/pedidos/${id}/cancelar`, { method: 'PUT' });
    mostrarMensaje(`Pedido #${id} cancelado. Se repuso el stock.`);
    await refrescar();
  } catch (error) {
    mostrarError(error);
  }
}

// ===================== Eventos =====================

$('form-producto').addEventListener('submit', guardarProducto);
$('btn-cancelar-edicion').addEventListener('click', limpiarFormulario);

$('tabla-productos').addEventListener('click', (evento) => {
  const boton = evento.target.closest('button[data-accion]');
  if (!boton) {
    return;
  }
  const id = Number(boton.dataset.id);
  if (boton.dataset.accion === 'editar') {
    editarProducto(id);
  } else {
    eliminarProducto(id);
  }
});

let temporizadorBusqueda;
$('buscar').addEventListener('input', () => {
  clearTimeout(temporizadorBusqueda);
  temporizadorBusqueda = setTimeout(() => cargarProductos().catch(mostrarError), 300);
});
$('filtro-categoria').addEventListener('change', () => cargarProductos().catch(mostrarError));

$('form-item').addEventListener('submit', agregarItem);
$('items-pedido').addEventListener('click', (evento) => {
  const boton = evento.target.closest('button[data-indice]');
  if (boton) {
    itemsPedido.splice(Number(boton.dataset.indice), 1);
    mostrarItems();
  }
});
$('btn-confirmar-pedido').addEventListener('click', confirmarPedido);

$('lista-pedidos').addEventListener('click', (evento) => {
  const boton = evento.target.closest('button[data-cancelar]');
  if (boton) {
    cancelarPedido(Number(boton.dataset.cancelar));
  }
});

// ===================== Inicio =====================

async function iniciar() {
  try {
    await cargarCategorias();
    await refrescar();
    mostrarItems();
  } catch (error) {
    mostrarError(error);
  }
}

iniciar();
