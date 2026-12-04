(function (global) {
    'use strict';

    const API = global.VentaLapAPI;
    const STORAGE_KEY = 'ventalap_carrito';

    const formatoMoneda = new Intl.NumberFormat('es-MX', {
        style: 'currency',
        currency: 'MXN'
    });

    function escaparHtml(texto) {
        return String(texto ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    function mostrarMensaje(elemento, texto, tipo) {
        if (!elemento) return;
        elemento.textContent = texto || '';
        elemento.classList.remove('is-error', 'is-exito', 'is-cargando');
        if (tipo) elemento.classList.add(tipo);
    }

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
        renderizarCarrito();
    }

    function agregar(laptop, cantidad = 1) {
        if (!laptop || !laptop.id) return { ok: false, mensaje: 'Equipo inválido.' };

        const stock = Number(laptop.stock || 0);
        if (!laptop.disponible || stock <= 0) {
            return { ok: false, mensaje: 'Este equipo está agotado.' };
        }

        const items = obtenerItems();
        const existente = items.find((it) => Number(it.id) === Number(laptop.id));

        if (existente) {
            if (existente.cantidad + cantidad > stock) {
                existente.cantidad = stock;
                guardarItems(items);
                return { ok: true, mensaje: `Máximo disponible: ${stock} unidades.` };
            }
            existente.cantidad += cantidad;
            existente.stock = stock;
            existente.precio = Number(laptop.precio);
        } else {
            items.push({
                id: Number(laptop.id),
                marca: laptop.marca || '',
                modelo: laptop.modelo || '',
                precio: Number(laptop.precio || 0),
                stock,
                cantidad: Math.min(cantidad, stock)
            });
        }

        guardarItems(items);
        return { ok: true, mensaje: 'Agregado al carrito.' };
    }

    function actualizarCantidad(laptopId, nuevaCantidad) {
        const items = obtenerItems();
        const idx = items.findIndex((it) => Number(it.id) === Number(laptopId));
        if (idx === -1) return;

        if (nuevaCantidad <= 0) {
            items.splice(idx, 1);
        } else {
            items[idx].cantidad = Math.min(nuevaCantidad, Number(items[idx].stock || 99));
        }
        guardarItems(items);
    }

    function vaciar() {
        guardarItems([]);
    }

    function calcularTotal() {
        return obtenerItems().reduce(
            (acc, it) => acc + Number(it.precio || 0) * Number(it.cantidad || 0),
            0
        );
    }

    function renderizarCarrito() {
        const lista = document.getElementById('carrito-lista');
        const vacio = document.getElementById('carrito-vacio');
        const totalEl = document.getElementById('carrito-total');
        const btnComprar = document.getElementById('btn-comprar');

        if (!lista) return;

        const items = obtenerItems();
        const total = calcularTotal();

        if (totalEl) totalEl.textContent = formatoMoneda.format(total);
        if (btnComprar) btnComprar.disabled = items.length === 0;
        if (vacio) vacio.hidden = items.length > 0;

        if (items.length === 0) {
            lista.innerHTML = '';
            return;
        }

        lista.innerHTML = items.map((it) => {
            const nombre = `${it.marca} ${it.modelo}`.trim();
            const subtotal = Number(it.precio) * Number(it.cantidad);
            return `
                <li data-laptop-id="${it.id}">
                    <div>
                        <strong>${escaparHtml(nombre)}</strong>
                        <span>${it.cantidad} × ${formatoMoneda.format(it.precio)} = ${formatoMoneda.format(subtotal)}</span>
                    </div>
                    <div>
                        <button type="button" class="btn btn--secundario btn--chico" data-accion="restar" aria-label="Restar">−</button>
                        <button type="button" class="btn btn--secundario btn--chico" data-accion="sumar" aria-label="Sumar">+</button>
                        <button type="button" class="btn btn--secundario btn--chico" data-accion="eliminar">Quitar</button>
                    </div>
                </li>`;
        }).join('');
    }

    function vincularEventos() {
        const lista = document.getElementById('carrito-lista');
        if (lista) {
            lista.addEventListener('click', (event) => {
                const btn = event.target.closest('button[data-accion]');
                if (!btn) return;
                const li = btn.closest('li[data-laptop-id]');
                if (!li) return;

                const id = Number(li.dataset.laptopId);
                const actual = obtenerItems().find((it) => Number(it.id) === id);
                if (!actual) return;

                if (btn.dataset.accion === 'sumar') actualizarCantidad(id, actual.cantidad + 1);
                if (btn.dataset.accion === 'restar') actualizarCantidad(id, actual.cantidad - 1);
                if (btn.dataset.accion === 'eliminar') actualizarCantidad(id, 0);
            });
        }

        const form = document.getElementById('form-compra');
        if (!form) return;

        const inputDireccion = document.getElementById('compra-direccion');
        const selectPago = document.getElementById('compra-pago');
        const mensajeEl = document.getElementById('compra-mensaje');
        const btnComprar = document.getElementById('btn-comprar');

        form.addEventListener('submit', async (event) => {
            event.preventDefault();

            const items = obtenerItems();
            if (items.length === 0) {
                mostrarMensaje(mensajeEl, 'Agrega al menos una laptop al carrito.', 'is-error');
                return;
            }

            if (!API || !API.estaAutenticado()) {
                mostrarMensaje(mensajeEl, 'Inicia sesión para finalizar tu compra. Redirigiendo…', 'is-error');
                global.setTimeout(() => {
                    global.location.href = `${API.BASE_URL}/login.jsp?redirect=/index.jsp`;
                }, 1000);
                return;
            }

            const direccionEnvio = inputDireccion ? inputDireccion.value.trim() : '';
            const metodoPago = selectPago ? selectPago.value.trim() : '';

            if (direccionEnvio.length < 10) {
                mostrarMensaje(mensajeEl, 'Escribe una dirección de envío completa (mínimo 10 caracteres).', 'is-error');
                if (inputDireccion) inputDireccion.focus();
                return;
            }
            if (!metodoPago) {
                mostrarMensaje(mensajeEl, 'Selecciona un método de pago.', 'is-error');
                if (selectPago) selectPago.focus();
                return;
            }

            if (btnComprar) btnComprar.disabled = true;
            mostrarMensaje(mensajeEl, 'Registrando tu pedido…', 'is-cargando');

            try {
                const detalles = items.map((it) => ({
                    laptopId: it.id,
                    cantidad: it.cantidad
                }));

                const respPedido = await API.pedidos.crear(direccionEnvio, detalles);
                const pedidoId = respPedido?.data?.id;

                let folio = '';
                if (pedidoId) {
                    const respVenta = await API.ventas.registrarPago(pedidoId, metodoPago);
                    folio = respVenta?.data?.folio || '';
                }

                vaciar();
                form.reset();
                mostrarMensaje(
                    mensajeEl,
                    `¡Compra confirmada!${folio ? ` Folio: ${folio}.` : ''} Redirigiendo a Mis compras…`,
                    'is-exito'
                );

                global.setTimeout(() => {
                    global.location.href = `${API.BASE_URL}/mis-compras.jsp`;
                }, 1400);
            } catch (error) {
                mostrarMensaje(mensajeEl, error.message || 'No se pudo completar la compra.', 'is-error');
                if (btnComprar) btnComprar.disabled = false;
            }
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        renderizarCarrito();
        vincularEventos();
    });

    global.VentaLapCarrito = { agregar, vaciar, obtenerItems };
})(window);