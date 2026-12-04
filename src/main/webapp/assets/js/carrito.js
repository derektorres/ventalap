/* 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/JavaScript.js to edit this template
 */

(function (global) {
    'use strict';

    const API = global.VentaLapAPI;
    const STORAGE_KEY = 'ventalap_carrito';
    const TASA_IVA = 0.16;

    // Ajusta estos selectores si algun ID difiere en tu carrito.jsp
    const SELECTORES = {
        lista: '#carrito-items, #carrito-lista, #lista-carrito',
        vacio: '#carrito-vacio',
        contenido: '#carrito-contenido',
        subtotal: '#carrito-subtotal',
        iva: '#carrito-iva',
        total: '#carrito-total',
        contadorNav: '#carrito-contador, .carrito-contador',
        formCheckout: '#form-checkout, #form-pedido',
        direccion: '#checkout-direccion, [name="direccionEnvio"]',
        metodoPago: '#checkout-metodo-pago, [name="metodoPago"]',
        mensaje: '#carrito-mensaje, #checkout-mensaje',
        btnVaciar: '#btn-vaciar-carrito'
    };

    const formatoMoneda = new Intl.NumberFormat('es-MX', {
        style: 'currency',
        currency: 'MXN'
    });

    function $(selector) {
        return document.querySelector(selector);
    }

    function escaparHtml(texto) {
        return String(texto ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function resolverImagen(url) {
        if (!url) return `${API ? API.BASE_URL : ''}/assets/img/laptop-placeholder.png`;
        if (/^https?:\/\//i.test(url) || url.startsWith('/')) return url;
        return `${API ? API.BASE_URL : ''}/${url}`;
    }

    function mostrarMensaje(elemento, texto, tipo) {
        if (!elemento) return;
        elemento.textContent = texto || '';
        elemento.classList.remove('is-error', 'is-exito', 'is-cargando');
        if (tipo) elemento.classList.add(tipo);
    }

    // --- Persistencia y operaciones del carrito ---

    function obtenerItems() {
        try {
            const raw = global.localStorage.getItem(STORAGE_KEY);
            const parsed = raw ? JSON.parse(raw) : [];
            return Array.isArray(parsed) ? parsed : [];
        } catch {
            return [];
        }
    }

    function guardarItems(items) {
        global.localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
        actualizarContadorNav();
        global.dispatchEvent(new CustomEvent('ventalap:carrito-cambio', {
            detail: { items, totales: obtenerTotales() }
        }));
    }

    function agregar(laptop, cantidad = 1) {
        if (!laptop || !laptop.id) {
            return { ok: false, mensaje: 'Producto inválido.' };
        }
        const stockDisponible = Number(laptop.stock ?? 0);
        if (!laptop.disponible || stockDisponible <= 0) {
            return { ok: false, mensaje: 'Este equipo está agotado.' };
        }

        const items = obtenerItems();
        const existente = items.find((it) => Number(it.id) === Number(laptop.id));
        const cantAgregar = Math.max(1, Number(cantidad) || 1);

        if (existente) {
            const nuevaCantidad = existente.cantidad + cantAgregar;
            if (nuevaCantidad > stockDisponible) {
                existente.cantidad = stockDisponible;
                existente.stock = stockDisponible;
                guardarItems(items);
                return {
                    ok: true,
                    mensaje: `Alcanzaste el máximo disponible (${stockDisponible} uds.).`
                };
            }
            existente.cantidad = nuevaCantidad;
            existente.stock = stockDisponible;
            existente.precio = Number(laptop.precio);
        } else {
            items.push({
                id: Number(laptop.id),
                marca: laptop.marca || '',
                modelo: laptop.modelo || '',
                procesador: laptop.procesador || '',
                ramGb: Number(laptop.ramGb || 0),
                almacenamientoGb: Number(laptop.almacenamientoGb || 0),
                condicion: laptop.condicion || '',
                incluyeMochila: Boolean(laptop.incluyeMochila),
                precio: Number(laptop.precio || 0),
                stock: stockDisponible,
                imagenUrl: laptop.imagenUrl || '',
                cantidad: Math.min(cantAgregar, stockDisponible)
            });
        }

        guardarItems(items);
        return { ok: true, mensaje: 'Equipo agregado al carrito.' };
    }

    function actualizarCantidad(laptopId, nuevaCantidad) {
        const items = obtenerItems();
        const idx = items.findIndex((it) => Number(it.id) === Number(laptopId));
        if (idx === -1) return;

        const cant = Number(nuevaCantidad);
        if (!Number.isFinite(cant) || cant <= 0) {
            items.splice(idx, 1);
        } else {
            const max = Number(items[idx].stock || 99);
            items[idx].cantidad = Math.min(Math.floor(cant), max);
        }

        guardarItems(items);
        renderizarCarrito();
    }

    function eliminar(laptopId) {
        const items = obtenerItems().filter((it) => Number(it.id) !== Number(laptopId));
        guardarItems(items);
        renderizarCarrito();
    }

    function vaciar() {
        guardarItems([]);
        renderizarCarrito();
    }

    function contarArticulos() {
        return obtenerItems().reduce((acc, it) => acc + Number(it.cantidad || 0), 0);
    }

    function obtenerTotales() {
        const items = obtenerItems();
        const subtotal = items.reduce(
            (acc, it) => acc + Number(it.precio || 0) * Number(it.cantidad || 0),
            0
        );
        const iva = Number((subtotal * TASA_IVA).toFixed(2));
        const total = Number((subtotal + iva).toFixed(2));
        return {
            subtotal: Number(subtotal.toFixed(2)),
            iva,
            total
        };
    }

    // --- Contador en la barra de navegacion ---

    function actualizarContadorNav() {
        const cantidad = contarArticulos();
        const badges = document.querySelectorAll(SELECTORES.contadorNav);

        if (badges.length > 0) {
            badges.forEach((badge) => {
                badge.textContent = String(cantidad);
                badge.hidden = cantidad === 0;
            });
            return;
        }

        const linkCarrito = document.querySelector('header nav a[href$="carrito.jsp"]');
        if (!linkCarrito) return;

        let span = linkCarrito.querySelector('.carrito-contador');
        if (!span) {
            span = document.createElement('span');
            span.className = 'carrito-contador badge';
            linkCarrito.appendChild(document.createTextNode(' '));
            linkCarrito.appendChild(span);
        }
        span.textContent = String(cantidad);
        span.hidden = cantidad === 0;
    }

    // --- Renderizado de carrito.jsp ---

    function renderizarCarrito() {
        const contenedor = $(SELECTORES.lista);
        if (!contenedor) return;

        const items = obtenerItems();
        const bloqueVacio = $(SELECTORES.vacio);
        const bloqueContenido = $(SELECTORES.contenido);
        const totales = obtenerTotales();

        const elSub = $(SELECTORES.subtotal);
        const elIva = $(SELECTORES.iva);
        const elTot = $(SELECTORES.total);
        if (elSub) elSub.textContent = formatoMoneda.format(totales.subtotal);
        if (elIva) elIva.textContent = formatoMoneda.format(totales.iva);
        if (elTot) elTot.textContent = formatoMoneda.format(totales.total);

        if (items.length === 0) {
            contenedor.innerHTML = '';
            if (bloqueVacio) bloqueVacio.hidden = false;
            if (bloqueContenido) bloqueContenido.hidden = true;
            if (!bloqueVacio) {
                contenedor.innerHTML = `
                    <p class="estado-vacio">
                        Tu carrito está vacío.
                        <a href="${API ? API.BASE_URL : ''}/index.jsp">Explorar catálogo</a>
                    </p>`;
            }
            return;
        }

        if (bloqueVacio) bloqueVacio.hidden = true;
        if (bloqueContenido) bloqueContenido.hidden = false;

        contenedor.innerHTML = items.map((item) => {
            const subItem = Number(item.precio) * Number(item.cantidad);
            const titulo = `${item.marca} ${item.modelo}`.trim();
            const specs = [
                item.procesador,
                item.ramGb ? `${item.ramGb} GB RAM` : '',
                item.almacenamientoGb ? `${item.almacenamientoGb} GB` : ''
            ].filter(Boolean).join(' · ');

            return `
                <article class="carrito-item" data-laptop-id="${item.id}">
                    <img class="carrito-item__img"
                         src="${escaparHtml(resolverImagen(item.imagenUrl))}"
                         alt="${escaparHtml(titulo)}"
                         loading="lazy">
                    <div class="carrito-item__info">
                        <h3 class="carrito-item__titulo">${escaparHtml(titulo)}</h3>
                        ${specs ? `<p class="carrito-item__specs">${escaparHtml(specs)}</p>` : ''}
                        <p class="carrito-item__precio-unit">
                            ${formatoMoneda.format(item.precio)} c/u
                            ${item.incluyeMochila ? ' · <span class="badge">Incluye mochila</span>' : ''}
                        </p>
                    </div>
                    <div class="carrito-item__cantidad">
                        <button type="button" class="btn btn--secundario btn--chico" data-accion="restar" aria-label="Disminuir cantidad">−</button>
                        <input type="number"
                               class="carrito-item__input"
                               value="${item.cantidad}"
                               min="1"
                               max="${item.stock}"
                               aria-label="Cantidad de ${escaparHtml(titulo)}">
                        <button type="button" class="btn btn--secundario btn--chico" data-accion="sumar" aria-label="Aumentar cantidad">+</button>
                    </div>
                    <div class="carrito-item__subtotal">
                        <strong>${formatoMoneda.format(subItem)}</strong>
                        <button type="button" class="btn btn--peligro btn--chico" data-accion="eliminar">Quitar</button>
                    </div>
                </article>`;
        }).join('');
    }

    function vincularEventosCarrito() {
        const contenedor = $(SELECTORES.lista);
        if (contenedor) {
            contenedor.addEventListener('click', (event) => {
                const btn = event.target.closest('button[data-accion]');
                if (!btn) return;
                const fila = btn.closest('[data-laptop-id]');
                if (!fila) return;

                const id = Number(fila.dataset.laptopId);
                const actual = obtenerItems().find((it) => Number(it.id) === id);
                if (!actual) return;

                const accion = btn.dataset.accion;
                if (accion === 'sumar') actualizarCantidad(id, actual.cantidad + 1);
                if (accion === 'restar') actualizarCantidad(id, actual.cantidad - 1);
                if (accion === 'eliminar') eliminar(id);
            });

            contenedor.addEventListener('change', (event) => {
                const input = event.target.closest('.carrito-item__input');
                if (!input) return;
                const fila = input.closest('[data-laptop-id]');
                if (!fila) return;
                actualizarCantidad(Number(fila.dataset.laptopId), Number(input.value));
            });
        }

        const btnVaciar = $(SELECTORES.btnVaciar);
        if (btnVaciar) {
            btnVaciar.addEventListener('click', () => {
                if (obtenerItems().length > 0 && global.confirm('¿Deseas vaciar tu carrito?')) {
                    vaciar();
                }
            });
        }
    }

    // --- Checkout contra POST /api/pedidos ---

    async function enviarPedidoApi(payload) {
        if (API && API.pedidos && typeof API.pedidos.crear === 'function') {
            return API.pedidos.crear(payload);
        }
        if (API && typeof API.request === 'function') {
            return API.request('/api/pedidos', {
                method: 'POST',
                body: JSON.stringify(payload)
            });
        }
        const token = API && typeof API.getToken === 'function' ? API.getToken() : null;
        const res = await fetch(`${API ? API.BASE_URL : ''}/api/pedidos`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                ...(token ? { Authorization: `Bearer ${token}` } : {})
            },
            body: JSON.stringify(payload)
        });
        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            throw new Error(data.mensaje || data.error || 'No se pudo registrar el pedido.');
        }
        return data;
    }

    function inicializarCheckout() {
        const form = $(SELECTORES.formCheckout);
        if (!form) return;

        const inputDireccion = $(SELECTORES.direccion);
        const inputMetodo = $(SELECTORES.metodoPago);
        const mensajeEl = $(SELECTORES.mensaje);
        const btnEnviar = form.querySelector('button[type="submit"]');

        form.addEventListener('submit', async (event) => {
            event.preventDefault();

            const items = obtenerItems();
            if (items.length === 0) {
                mostrarMensaje(mensajeEl, 'Agrega al menos un equipo antes de finalizar tu pedido.', 'is-error');
                return;
            }

            if (API && !API.estaAutenticado()) {
                mostrarMensaje(mensajeEl, 'Debes iniciar sesión para completar tu compra. Redirigiendo…', 'is-error');
                global.setTimeout(() => {
                    global.location.href = `${API.BASE_URL}/login.jsp?redirect=/carrito.jsp`;
                }, 1000);
                return;
            }

            const direccionEnvio = inputDireccion ? inputDireccion.value.trim() : '';
            const metodoPago = inputMetodo ? inputMetodo.value.trim() : 'Tarjeta';

            if (direccionEnvio.length < 10) {
                mostrarMensaje(mensajeEl, 'Ingresa una dirección de envío completa (mínimo 10 caracteres).', 'is-error');
                if (inputDireccion) inputDireccion.focus();
                return;
            }

            const totales = obtenerTotales();
            const payload = {
                direccionEnvio,
                metodoPago,
                subtotal: totales.subtotal,
                iva: totales.iva,
                total: totales.total,
                detalles: items.map((it) => ({
                    laptopId: it.id,
                    cantidad: it.cantidad,
                    precioUnitario: it.precio,
                    subtotal: Number((it.precio * it.cantidad).toFixed(2))
                }))
            };

            if (btnEnviar) btnEnviar.disabled = true;
            mostrarMensaje(mensajeEl, 'Procesando tu pedido…', 'is-cargando');

            try {
                const respuesta = await enviarPedidoApi(payload);
                const pedido = (respuesta && respuesta.datos) ? respuesta.datos : respuesta;
                const folio = pedido?.venta?.folio || (pedido?.id ? `#${pedido.id}` : '');

                vaciar();
                mostrarMensaje(
                    mensajeEl,
                    `Pedido confirmado${folio ? ` (${folio})` : ''}. Redirigiendo a tu historial…`,
                    'is-exito'
                );

                global.setTimeout(() => {
                    global.location.href = `${API ? API.BASE_URL : ''}/historial.jsp`;
                }, 1500);
            } catch (error) {
                mostrarMensaje(mensajeEl, error.message || 'Ocurrió un error al procesar el pedido.', 'is-error');
                if (btnEnviar) btnEnviar.disabled = false;
            }
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        actualizarContadorNav();
        renderizarCarrito();
        vincularEventosCarrito();
        inicializarCheckout();
    });

    global.VentaLapCarrito = {
        obtenerItems,
        agregar,
        actualizarCantidad,
        eliminar,
        vaciar,
        contarArticulos,
        obtenerTotales,
        actualizarContadorNav
    };
})(window);
