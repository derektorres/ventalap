/* 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/JavaScript.js to edit this template
 */


(function (global) {
    'use strict';

    const TOKEN_KEY = 'ventalap_token';
    const USER_KEY = 'ventalap_usuario';

    /**
     * Resuelve el contextPath de Tomcat (ej. "/ventalap") de forma automatica.
     */
    function obtenerBaseUrl() {
        if (typeof global.CONTEXT_PATH === 'string') {
            return global.CONTEXT_PATH.replace(/\/$/, '');
        }
        if (typeof global.APP_CONTEXT === 'string') {
            return global.APP_CONTEXT.replace(/\/$/, '');
        }
        const metaContext = document.querySelector('meta[name="context-path"]');
        if (metaContext && metaContext.content) {
            return metaContext.content.replace(/\/$/, '');
        }
        if (document.body && document.body.dataset && document.body.dataset.contextPath) {
            return document.body.dataset.contextPath.replace(/\/$/, '');
        }

        const segmentos = global.location.pathname.split('/').filter(Boolean);
        if (segmentos.length > 0 && !segmentos[0].includes('.')) {
            return '/' + segmentos[0];
        }
        return '';
    }

    const BASE_URL = obtenerBaseUrl();

    // --- Gestion de sesion JWT en localStorage ---

    function getToken() {
        return global.localStorage.getItem(TOKEN_KEY);
    }

    function getUsuario() {
        const raw = global.localStorage.getItem(USER_KEY);
        if (!raw) return null;
        try {
            return JSON.parse(raw);
        } catch (e) {
            global.localStorage.removeItem(USER_KEY);
            return null;
        }
    }

    function guardarSesion(token, usuario) {
        if (token) {
            global.localStorage.setItem(TOKEN_KEY, token);
        }
        if (usuario) {
            global.localStorage.setItem(USER_KEY, JSON.stringify(usuario));
        }
    }

    function cerrarSesion() {
        global.localStorage.removeItem(TOKEN_KEY);
        global.localStorage.removeItem(USER_KEY);
    }

    function estaAutenticado() {
        return Boolean(getToken() && getUsuario());
    }

    // --- Cliente fetch centralizado ---

    async function request(endpoint, options = {}) {
        const {
            method = 'GET',
            body = null,
            auth = true,
            headers: customHeaders = {}
        } = options;

        const headers = Object.assign(
            { Accept: 'application/json' },
            customHeaders
        );

        if (body !== null && !(body instanceof FormData)) {
            headers['Content-Type'] = 'application/json; charset=UTF-8';
        }

        if (auth) {
            const token = getToken();
            if (token) {
                headers['Authorization'] = `Bearer ${token}`;
            }
        }

        const fetchConfig = {
            method,
            headers
        };

        if (body !== null) {
            fetchConfig.body = body instanceof FormData ? body : JSON.stringify(body);
        }

        const response = await fetch(`${BASE_URL}${endpoint}`, fetchConfig);
        const rawText = await response.text();

        let data = null;
        if (rawText) {
            try {
                data = JSON.parse(rawText);
            } catch (e) {
                data = {
                    ok: false,
                    mensaje: `Respuesta inesperada del servidor (HTTP ${response.status}).`
                };
            }
        }

        if (!response.ok || (data && data.ok === false)) {
            if (response.status === 401 && auth && getToken()) {
                cerrarSesion();
            }
            const mensaje = (data && data.mensaje)
                ? data.mensaje
                : `Error en la solicitud (HTTP ${response.status}).`;
            const error = new Error(mensaje);
            error.status = response.status;
            error.data = data;
            throw error;
        }

        return data;
    }

    // --- Endpoints mapeados a controller.api ---

    const auth = {
        login(correo, password) {
            return request('/api/auth/login', {
                method: 'POST',
                auth: false,
                body: { correo, password }
            });
        },
        register(nombreCompleto, correo, password, telefono, fechaNacimiento) {
            return request('/api/auth/register', {
                method: 'POST',
                auth: false,
                body: { nombreCompleto, correo, password, telefono, fechaNacimiento }
            });
        }
    };

    const categorias = {
        listar() {
            return request('/api/categorias', { auth: false });
        },
        obtenerPorId(id) {
            return request(`/api/categorias/${encodeURIComponent(id)}`, { auth: false });
        }
    };

    const laptops = {
        listar(filtros = {}) {
            const params = new URLSearchParams();
            const claves = ['categoriaId', 'marca', 'condicion', 'precioMax', 'busqueda'];

            claves.forEach((clave) => {
                const valor = filtros[clave];
                if (valor !== undefined && valor !== null && String(valor).trim() !== '') {
                    params.append(clave, String(valor).trim());
                }
            });

            const query = params.toString();
            const url = query ? `/api/laptops?${query}` : '/api/laptops';
            return request(url, { auth: false });
        },
        obtenerPorId(id) {
            return request(`/api/laptops/${encodeURIComponent(id)}`, { auth: false });
        }
    };

    const pedidos = {
        listarMios() {
            return request('/api/pedidos', { method: 'GET', auth: true });
        },
        obtenerPorId(id) {
            return request(`/api/pedidos/${encodeURIComponent(id)}`, { method: 'GET', auth: true });
        },
        crear(direccionEnvio, detalles) {
            return request('/api/pedidos', {
                method: 'POST',
                auth: true,
                body: { direccionEnvio, detalles }
            });
        }
    };

    const ventas = {
        obtenerPorPedido(pedidoId) {
            return request(`/api/ventas/pedido/${encodeURIComponent(pedidoId)}`, {
                method: 'GET',
                auth: true
            });
        },
        registrarPago(pedidoId, metodoPago) {
            return request('/api/ventas', {
                method: 'POST',
                auth: true,
                body: { pedidoId, metodoPago }
            });
        }
    };

    global.VentaLapAPI = {
        BASE_URL,
        getToken,
        getUsuario,
        guardarSesion,
        cerrarSesion,
        estaAutenticado,
        request,
        auth,
        categorias,
        laptops,
        pedidos,
        ventas
    };
})(window);