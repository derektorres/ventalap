/* 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/JavaScript.js to edit this template
 */

(function (global) {
    'use strict';

    const API = global.VentaLapAPI;
    if (!API) {
        console.error('VentaLapAPI no está disponible. Carga api.js antes que historial.js.');
        return;
    }

    // Ajusta estos selectores si algun ID difiere en tu historial.jsp
    const SELECTORES = {
        lista: '#historial-lista, #lista-pedidos, #pedidos-contenedor',
        estado: '#historial-estado, #historial-mensaje',
        filtroEstado: '#filtro-estado-pedido'
    };

    const formatoMoneda = new Intl.NumberFormat('es-MX', {
        style: 'currency',
        currency: 'MXN'
    });

    const formatoFecha = new Intl.DateTimeFormat('es-MX', {
        dateStyle: 'medium',
        timeStyle: 'short'
    });

    const estado = {
        pedidos: [],
        mapaLaptops: new Map()
    };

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

    function formatearFecha(valor) {
        if (!valor) return '—';
        const fecha = new Date(valor);
        return Number.isNaN(fecha.getTime()) ? String(valor) : formatoFecha.format(fecha);
    }

    function extraerLista(respuesta) {
        if (Array.isArray(respuesta)) return respuesta;
        if (respuesta && Array.isArray(respuesta.datos)) return respuesta.datos;
        if (respuesta && Array.isArray(respuesta.items)) return respuesta.items;
        return [];
    }

    function mostrarEstado(texto, tipo) {
        const el = $(SELECTORES.estado);
        if (!el) return;
        el.textContent = texto || '';
        el.classList.remove('is-error', 'is-exito', 'is-cargando');
        if (tipo) el.classList.add(tipo);
    }

    function claseEstadoPedido(textoEstado) {
        const normalizado = String(textoEstado || '')
            .toLowerCase()
            .normalize('NFD')
            .replace(/[\u0300-\u036f]/g, '');

        if (normalizado.includes('entreg')) return 'badge--exito';
        if (normalizado.includes('cancel')) return 'badge--error';
        if (normalizado.includes('envi')) return 'badge--info';
        return 'badge--pendiente';
    }

    async function consultarPedidosApi() {
        if (API.pedidos && typeof API.pedidos.listarMios === 'function') {
            return API.pedidos.listarMios();
        }
        if (API.pedidos && typeof API.pedidos.listar === 'function') {
            return API.pedidos.listar();
        }
        if (typeof API.request === 'function') {
            return API.request('/api/pedidos', { method: 'GET' });
        }
        const token = typeof API.getToken === 'function' ? API.getToken() : null;
        const res = await fetch(`${API.BASE_URL}/api/pedidos`, {
            headers: token ? { Authorization: `Bearer ${token}` } : {}
        });
        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            throw new Error(data.mensaje || 'No se pudo obtener tu historial de pedidos.');
        }
        return data;
    }

    async function cargarMapaLaptops() {
        try {
            const resp = (API.laptops && typeof API.laptops.listar === 'function')
                ? await API.laptops.listar()
                : await fetch(`${API.BASE_URL}/api/laptops`).then((r) => r.json());

            extraerLista(resp).forEach((lap) => {
                estado.mapaLaptops.set(
                    Number(lap.id),
                    `${lap.marca || ''} ${lap.modelo || ''}`.trim() || `Laptop #${lap.id}`
                );
            });
        } catch {
            // Si falla, simplemente se mostrara "Laptop #<id>"
        }
    }

    function renderizarDetalles(detalles) {
        if (!Array.isArray(detalles) || detalles.length === 0) {
            return '<p class="texto-suave">Sin artículos registrados en este pedido.</p>';
        }

        const filas = detalles.map((det) => {
            const nombre = estado.mapaLaptops.get(Number(det.laptopId)) || `Laptop #${det.laptopId}`;
            return `
                <tr>
                    <td>${escaparHtml(nombre)}</td>
                    <td>${Number(det.cantidad)}</td>
                    <td>${formatoMoneda.format(Number(det.precioUnitario || 0))}</td>
                    <td>${formatoMoneda.format(Number(det.subtotal || 0))}</td>
                </tr>`;
        }).join('');

        return `
            <table class="tabla-detalles">
                <thead>
                    <tr>
                        <th>Equipo</th>
                        <th>Cant.</th>
                        <th>Precio unit.</th>
                        <th>Subtotal</th>
                    </tr>
                </thead>
                <tbody>${filas}</tbody>
            </table>`;
    }

    function renderizarTimeline(historial) {
        if (!Array.isArray(historial) || historial.length === 0) return '';

        const items = historial.map((h) => `
            <li class="timeline__item">
                <span class="timeline__fecha">${escaparHtml(formatearFecha(h.fechaCambio))}</span>
                <strong class="timeline__cambio">
                    ${h.estadoAnterior ? `${escaparHtml(h.estadoAnterior)} → ` : ''}${escaparHtml(h.estadoNuevo)}
                </strong>
                ${h.comentario ? `<p class="timeline__comentario">${escaparHtml(h.comentario)}</p>` : ''}
            </li>`).join('');

        return `
            <div class="pedido-card__historial">
                <h4>Seguimiento de estado</h4>
                <ul class="timeline">${items}</ul>
            </div>`;
    }

    function renderizarVenta(venta) {
        if (!venta) return '';
        return `
            <div class="pedido-card__venta">
                <p><strong>Folio:</strong> ${escaparHtml(venta.folio || '—')}</p>
                <p><strong>Método de pago:</strong> ${escaparHtml(venta.metodoPago || '—')}</p>
                <p>
                    <strong>Desglose:</strong>
                    Subtotal ${formatoMoneda.format(Number(venta.subtotal || 0))} ·
                    IVA ${formatoMoneda.format(Number(venta.iva || 0))} ·
                    Total ${formatoMoneda.format(Number(venta.total || 0))}
                </p>
            </div>`;
    }

    function renderizarPedidos() {
        const contenedor = $(SELECTORES.lista);
        if (!contenedor) return;

        const filtro = ($(SELECTORES.filtroEstado)?.value || '').trim().toLowerCase();
        const lista = filtro
            ? estado.pedidos.filter((p) => String(p.estado || '').toLowerCase() === filtro)
            : estado.pedidos;

        if (lista.length === 0) {
            contenedor.innerHTML = `
                <p class="estado-vacio">
                    ${filtro ? 'No tienes pedidos con ese estado.' : 'Todavía no has realizado ningún pedido.'}
                    <a href="${API.BASE_URL}/index.jsp">Ir al catálogo</a>
                </p>`;
            return;
        }

        contenedor.innerHTML = lista.map((pedido) => `
            <article class="pedido-card" data-pedido-id="${pedido.id}">
                <header class="pedido-card__header">
                    <div>
                        <h3>Pedido #${pedido.id}</h3>
                        <small>${escaparHtml(formatearFecha(pedido.fechaPedido))}</small>
                    </div>
                    <div class="pedido-card__resumen">
                        <span class="badge ${claseEstadoPedido(pedido.estado)}">
                            ${escaparHtml(pedido.estado || 'Pendiente')}
                        </span>
                        <strong class="pedido-card__total">
                            ${formatoMoneda.format(Number(pedido.total || 0))}
                        </strong>
                    </div>
                </header>

                <p class="pedido-card__direccion">
                    <strong>Dirección de envío:</strong> ${escaparHtml(pedido.direccionEnvio || '—')}
                </p>

                ${renderizarVenta(pedido.venta)}

                <details class="pedido-card__detalles">
                    <summary>Ver artículos y seguimiento</summary>
                    ${renderizarDetalles(pedido.detalles)}
                    ${renderizarTimeline(pedido.historial)}
                </details>
            </article>`).join('');
    }

    async function inicializar() {
        const contenedor = $(SELECTORES.lista);
        if (!contenedor) return;

        if (!API.estaAutenticado()) {
            mostrarEstado('Inicia sesión para consultar tu historial de pedidos.', 'is-error');
            contenedor.innerHTML = `
                <p class="estado-vacio">
                    Necesitas iniciar sesión para ver tus compras.
                    <a class="btn btn--primario" href="${API.BASE_URL}/login.jsp?redirect=/historial.jsp">
                        Iniciar sesión
                    </a>
                </p>`;
            return;
        }

        mostrarEstado('Cargando tus pedidos…', 'is-cargando');

        try {
            const [respPedidos] = await Promise.all([
                consultarPedidosApi(),
                cargarMapaLaptops()
            ]);

            estado.pedidos = extraerLista(respPedidos).sort(
                (a, b) => new Date(b.fechaPedido || 0) - new Date(a.fechaPedido || 0)
            );

            renderizarPedidos();
            mostrarEstado('', null);
        } catch (error) {
            mostrarEstado(error.message || 'No se pudo cargar tu historial.', 'is-error');
            contenedor.innerHTML = '';
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        const filtro = $(SELECTORES.filtroEstado);
        if (filtro) {
            filtro.addEventListener('change', renderizarPedidos);
        }
        inicializar();
    });
})(window);
