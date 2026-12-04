(function (global) {
    'use strict';

    const API = global.VentaLapAPI;
    if (!API) return;

    const formatoMoneda = new Intl.NumberFormat('es-MX', {
        style: 'currency',
        currency: 'MXN'
    });

    const formatoFecha = new Intl.DateTimeFormat('es-MX', {
        dateStyle: 'medium',
        timeStyle: 'short'
    });

    let pedidosCache = [];

    function escaparHtml(texto) {
        return String(texto ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    function formatearFecha(valor) {
        if (!valor) return '—';
        const fecha = new Date(valor);
        return Number.isNaN(fecha.getTime()) ? String(valor) : formatoFecha.format(fecha);
    }

    function mostrarEstadoCarga(texto, tipo) {
        const el = document.getElementById('historial-estado-carga');
        if (!el) return;
        el.textContent = texto || '';
        el.hidden = !texto;
        el.classList.remove('is-error', 'is-exito', 'is-cargando');
        if (tipo) el.classList.add(tipo);
    }

    function renderizarTabla() {
        const tbody = document.getElementById('historial-cuerpo');
        if (!tbody) return;

        const filtro = (document.getElementById('historial-estado')?.value || '').trim().toLowerCase();
        const lista = filtro
            ? pedidosCache.filter((p) => String(p.estado || '').toLowerCase() === filtro)
            : pedidosCache;

        if (lista.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6">Aún no hay pedidos para mostrar.</td></tr>';
            return;
        }

        tbody.innerHTML = lista.map((pedido) => {
            const estadoTexto = pedido.estado || 'Pendiente';
            const esPendiente = estadoTexto.toLowerCase() === 'pendiente';
            const accionHtml = esPendiente
                ? `<button type="button" class="btn btn--chico" data-accion="pagar" data-pedido-id="${pedido.id}">Pagar ahora</button>`
                : `<button type="button" class="btn btn--secundario btn--chico" data-accion="comprobante" data-pedido-id="${pedido.id}">Ver folio</button>`;

            return `
                <tr>
                    <td>#${pedido.id}</td>
                    <td>${escaparHtml(formatearFecha(pedido.fechaPedido))}</td>
                    <td>${escaparHtml(pedido.direccionEnvio || '—')}</td>
                    <td>${formatoMoneda.format(Number(pedido.total || 0))}</td>
                    <td>${escaparHtml(estadoTexto)}</td>
                    <td>${accionHtml}</td>
                </tr>`;
        }).join('');
    }

    async function cargarPedidos() {
        const tbody = document.getElementById('historial-cuerpo');
        if (!tbody) return;

        if (!API.estaAutenticado()) {
            mostrarEstadoCarga('Inicia sesión para ver tus compras.', 'is-error');
            tbody.innerHTML = `<tr><td colspan="6"><a href="${API.BASE_URL}/login.jsp?redirect=/mis-compras.jsp">Ir a iniciar sesión</a></td></tr>`;
            return;
        }

        mostrarEstadoCarga('Cargando tus pedidos…', 'is-cargando');

        try {
            const resp = await API.pedidos.listarMios();
            pedidosCache = Array.isArray(resp?.data) ? resp.data : [];
            renderizarTabla();
            mostrarEstadoCarga('', null);
        } catch (error) {
            mostrarEstadoCarga(error.message || 'No se pudieron cargar tus pedidos.', 'is-error');
        }
    }

    function vincularEventos() {
        const selectEstado = document.getElementById('historial-estado');
        if (selectEstado) {
            selectEstado.addEventListener('change', renderizarTabla);
        }

        const tbody = document.getElementById('historial-cuerpo');
        if (!tbody) return;

        tbody.addEventListener('click', async (event) => {
            const btn = event.target.closest('button[data-accion]');
            if (!btn) return;

            const pedidoId = Number(btn.dataset.pedidoId);
            const accion = btn.dataset.accion;

            if (accion === 'comprobante') {
                try {
                    const resp = await API.ventas.obtenerPorPedido(pedidoId);
                    const v = resp?.data;
                    if (v) {
                        global.alert(
                            `Comprobante Pedido #${pedidoId}\n` +
                            `Folio: ${v.folio}\n` +
                            `Método de pago: ${v.metodoPago}\n` +
                            `Subtotal: ${formatoMoneda.format(v.subtotal)}\n` +
                            `IVA (16%): ${formatoMoneda.format(v.iva)}\n` +
                            `Total: ${formatoMoneda.format(v.total)}`
                        );
                    }
                } catch (error) {
                    global.alert(error.message || 'No se encontró comprobante para este pedido.');
                }
            }

            if (accion === 'pagar') {
                const metodo = global.prompt('Método de pago (Tarjeta, Transferencia, PayPal o Efectivo):', 'Tarjeta');
                if (!metodo) return;
                try {
                    const resp = await API.ventas.registrarPago(pedidoId, metodo);
                    global.alert(`Pago registrado. Folio: ${resp?.data?.folio || ''}`);
                    cargarPedidos();
                } catch (error) {
                    global.alert(error.message || 'No se pudo registrar el pago.');
                }
            }
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        vincularEventos();
        cargarPedidos();
    });
})(window);