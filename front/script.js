'use strict';

// Dirección de la API. El front se abre con Live Server (http://127.0.0.1:5500),
// un origen distinto: por eso la API tiene configurado CORS.
const API = 'http://localhost:8080';

const moneda = new Intl.NumberFormat('es-AR', { style: 'currency', currency: 'ARS' });
const fechaHora = new Intl.DateTimeFormat('es-AR', { dateStyle: 'short', timeStyle: 'short' });

const $ = (id) => document.getElementById(id);

// La sesión (token JWT, email, rol y vencimiento) se guarda en el navegador para no
// tener que ingresar de nuevo al recargar la página.
const CLAVE_SESION = 'techlab.sesion';
let sesion = leerSesion();

let categorias = [];
let productos = [];     // lo que muestra la tabla (con filtros aplicados)
let catalogo = [];      // todos los productos, para el carrito y para contar productos por categoría
let itemsPedido = [];   // el carrito: [{ producto, cantidad }]

// ===================== Comunicación con la API =====================

/**
 * Hace la petición y devuelve el JSON; si la API responde un error, lanza su mensaje.
 * Si hay sesión, envía el token en el header Authorization.
 */
async function api(ruta, opciones = {}) {
  const headers = {};
  if (opciones.body) {
    headers['Content-Type'] = 'application/json';
  }
  if (sesion) {
    headers.Authorization = `Bearer ${sesion.token}`;
  }
  let respuesta;
  try {
    respuesta = await fetch(API + ruta, { ...opciones, headers });
  } catch {
    throw new Error(`No se pudo conectar con la API en ${API}. ¿Está corriendo?`);
  }
  if (respuesta.status === 204) {
    return null;
  }
  const cuerpo = await respuesta.json().catch(() => null);
  if (respuesta.status === 401 && sesion && !ruta.startsWith('/auth/')) {
    // El token venció o ya no es válido: se cierra la sesión local.
    cerrarSesion();
  }
  if (!respuesta.ok) {
    throw new Error(mensajeDeError(cuerpo, respuesta.status));
  }
  return cuerpo;
}

// Orden en que se muestran los errores por campo: el mismo del formulario.
const ORDEN_CAMPOS = ['email', 'password', 'nombre', 'precio', 'stock', 'categoriaId', 'items'];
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

// ===================== Sesión =====================

function leerSesion() {
  try {
    const guardada = JSON.parse(localStorage.getItem(CLAVE_SESION));
    if (guardada && new Date(guardada.vence) > new Date()) {
      return guardada;
    }
  } catch {
    // Sin acceso al almacenamiento o dato corrupto: se sigue sin sesión.
  }
  localStorage.removeItem(CLAVE_SESION);
  return null;
}

function iniciarSesion({ token, email, rol, vence }) {
  sesion = { token, email, rol, vence };
  try {
    localStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
  } catch {
    // Si el navegador no deja guardar, la sesión dura hasta recargar la página.
  }
  actualizarVista();
}

function cerrarSesion() {
  sesion = null;
  localStorage.removeItem(CLAVE_SESION);
  itemsPedido = [];
  $('lista-pedidos').innerHTML = '';
  limpiarFormulario();
  limpiarFormularioCategoria();
  actualizarVista();
}

const esAdmin = () => sesion?.rol === 'ADMIN';

/** Muestra u oculta cada parte de la página según haya sesión y según el rol. */
function actualizarVista() {
  $('form-login').hidden = Boolean(sesion);
  $('sesion-activa').hidden = !sesion;
  if (sesion) {
    $('sesion-email').textContent = sesion.email;
    $('sesion-rol').textContent = sesion.rol;
  }
  $('panel-producto').hidden = !esAdmin();
  $('panel-categorias').hidden = !esAdmin();
  $('aviso-carrito').hidden = Boolean(sesion);
  $('panel-carrito').hidden = !sesion;
  $('panel-pedidos').hidden = !sesion;
  $('titulo-pedidos').textContent = esAdmin() ? 'Pedidos de todos los clientes' : 'Mis pedidos';
  mostrarProductos();
  mostrarItems();
}

async function autenticar(evento, ruta) {
  evento?.preventDefault();
  const datos = { email: $('login-email').value, password: $('login-password').value };
  try {
    const respuesta = await api(ruta, { method: 'POST', body: JSON.stringify(datos) });
    $('form-login').reset();
    iniciarSesion(respuesta);
    mostrarMensaje(ruta === '/auth/registro'
      ? `Cuenta creada. Sesión iniciada como ${respuesta.email}.`
      : `Sesión iniciada como ${respuesta.email}.`);
    await refrescar();
  } catch (error) {
    mostrarError(error);
  }
}

function salir() {
  cerrarSesion();
  mostrarMensaje('Sesión cerrada.');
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
  // Al recargar la lista se conserva lo que estaba elegido, si la categoría sigue existiendo.
  const elegidaEnFormulario = $('categoria').value;
  const elegidaEnFiltro = $('filtro-categoria').value;
  $('categoria').innerHTML = `<option value="">Elegí una categoría</option>${opciones}`;
  $('filtro-categoria').innerHTML = `<option value="">Todas las categorías</option>${opciones}`;
  $('categoria').value = existeCategoria(elegidaEnFormulario) ? elegidaEnFormulario : '';
  $('filtro-categoria').value = existeCategoria(elegidaEnFiltro) ? elegidaEnFiltro : '';
  mostrarCategorias();
}

const existeCategoria = (id) => categorias.some((c) => String(c.id) === id);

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
  mostrarCategorias();
}

async function cargarValorInventario() {
  const { valorInventario } = await api('/productos/valor-inventario');
  $('valor-inventario').textContent = moneda.format(valorInventario);
}

async function cargarPedidos() {
  if (sesion) {
    mostrarPedidos(await api('/pedidos'));
  }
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
      <td class="acciones">${esAdmin() ? `
        <button type="button" class="enlace" data-accion="editar" data-id="${p.id}">Editar</button>
        <button type="button" class="enlace peligro" data-accion="eliminar" data-id="${p.id}">Eliminar</button>` : ''}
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

// ===================== Categorías (solo ADMIN) =====================

/** Lista las categorías con la cantidad de productos de cada una (sale del catálogo completo). */
function mostrarCategorias() {
  const cantidades = new Map();
  catalogo.forEach((p) => cantidades.set(p.categoria.id, (cantidades.get(p.categoria.id) ?? 0) + 1));
  $('lista-categorias').innerHTML = categorias.map((c) => {
    const cantidad = cantidades.get(c.id) ?? 0;
    return `
    <li>
      <span>
        ${escapar(c.nombre)}
        <small class="cantidad">${cantidad} ${cantidad === 1 ? 'producto' : 'productos'}</small>
      </span>
      <button type="button" class="enlace" data-categoria-accion="editar" data-id="${c.id}">Editar</button>
      <button type="button" class="enlace peligro" data-categoria-accion="eliminar" data-id="${c.id}">Eliminar</button>
    </li>`;
  }).join('');
}

async function guardarCategoria(evento) {
  evento.preventDefault();
  const id = $('categoria-id').value;
  try {
    const categoria = await api(id ? `/categorias/${id}` : '/categorias', {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify({ nombre: $('categoria-nombre').value }),
    });
    mostrarMensaje(id ? `Categoría renombrada a "${categoria.nombre}".` : `Categoría "${categoria.nombre}" creada.`);
    limpiarFormularioCategoria();
    // Un cambio de nombre también se ve en la tabla de productos.
    await cargarCategorias();
    await refrescar();
  } catch (error) {
    mostrarError(error);
  }
}

function editarCategoria(id) {
  const categoria = categorias.find((c) => c.id === id);
  $('categoria-id').value = categoria.id;
  $('categoria-nombre').value = categoria.nombre;
  $('etiqueta-categoria').textContent = `Renombrar "${categoria.nombre}"`;
  $('btn-guardar-categoria').textContent = 'Guardar';
  $('btn-cancelar-categoria').hidden = false;
  $('categoria-nombre').focus();
}

async function eliminarCategoria(id) {
  const categoria = categorias.find((c) => c.id === id);
  if (!confirm(`¿Eliminar la categoría "${categoria.nombre}"?`)) {
    return;
  }
  try {
    await api(`/categorias/${id}`, { method: 'DELETE' });
    mostrarMensaje(`Categoría "${categoria.nombre}" eliminada.`);
    if ($('categoria-id').value === String(id)) {
      limpiarFormularioCategoria();
    }
    await cargarCategorias();
    await refrescar();
  } catch (error) {
    mostrarError(error);
  }
}

function limpiarFormularioCategoria() {
  $('form-categoria').reset();
  $('categoria-id').value = '';
  $('etiqueta-categoria').textContent = 'Nueva categoría';
  $('btn-guardar-categoria').textContent = 'Agregar';
  $('btn-cancelar-categoria').hidden = true;
}

// ===================== Carrito y pedidos =====================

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
  $('items-pedido').innerHTML = itemsPedido.length
    ? itemsPedido.map((item, indice) => `
    <li>
      <span>${item.cantidad} × ${escapar(item.producto.nombre)}</span>
      <span class="num">${moneda.format(item.producto.precio * item.cantidad)}</span>
      <button type="button" class="enlace peligro" data-indice="${indice}" aria-label="Quitar">Quitar</button>
    </li>`).join('')
    : '<li class="vacio">El carrito está vacío.</li>';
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
        ${esAdmin() ? `<span class="pedido-usuario">${escapar(pedido.usuario ?? 'Sin usuario')}</span>` : ''}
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

$('form-login').addEventListener('submit', (evento) => autenticar(evento, '/auth/login'));
$('btn-registrarse').addEventListener('click', () => autenticar(null, '/auth/registro'));
$('btn-salir').addEventListener('click', salir);

$('form-producto').addEventListener('submit', guardarProducto);
$('btn-cancelar-edicion').addEventListener('click', limpiarFormulario);

$('form-categoria').addEventListener('submit', guardarCategoria);
$('btn-cancelar-categoria').addEventListener('click', limpiarFormularioCategoria);
$('lista-categorias').addEventListener('click', (evento) => {
  const boton = evento.target.closest('button[data-categoria-accion]');
  if (!boton) {
    return;
  }
  const id = Number(boton.dataset.id);
  if (boton.dataset.categoriaAccion === 'editar') {
    editarCategoria(id);
  } else {
    eliminarCategoria(id);
  }
});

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
  actualizarVista();
  try {
    await cargarCategorias();
    await refrescar();
  } catch (error) {
    mostrarError(error);
  }
}

iniciar();
