/* 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/JavaScript.js to edit this template
 */

(function (global) {
    'use strict';

    const API = global.VentaLapAPI;
    if (!API) {
        console.error('VentaLapAPI no está disponible. Carga api.js antes que catalogo.js.');
        return;
    }

    // Ajusta estos selectores si algun ID difiere en tu index.jsp / catalogo.jsp
    const SELECTORES = {
        grid: '#catalogo-grid, #lista-laptops, #catalogo-laptops',
        estado: '#catalogo-estado, #catalogo-mensaje',
        contadorResultados: '#catalogo-resultados',
        busqueda: '#filtro-busqueda, #buscar-laptop',
        categoria: '#filtro-categoria',
        condicion: '#filtro-condicion',
        precioMax: '#filtro-precio-max',
        orden: '#filtro-orden',
        btnLimpiar: '#btn-limpiar-filtros'
    };

    const formatoMoneda = new Intl.NumberFormat('es-MX', {
        style: 'currency',
        currency: 'MXN'
    });

    const estado = {
        laptops: [],
        categorias: new Map()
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

    function extraerLista(respuesta) {
        if (Array.isArray(respuesta)) return respuesta;
        if (respuesta && Array.isArray(respuesta.datos)) return respuesta.datos;
        if (respuesta && Array.isArray(respuesta.items)) return respuesta.items;
        return [];
    }

    function resolverImagen(url) {
        if (!url) return `${API.BASE_URL}/assets/img/laptop-placeholder.png`;
        if (/^https?:\/\//i.test(url) || url.startsWith('/')) return url;
        return `${API.BASE_URL}/${url}`;
    }

    function mostrarEstado(texto, tipo) {
        const el = $(SELECTORES.estado);
        if (!el) return;
        el.textContent = texto || '';
        el.classList.remove('is-error', 'is-exito', 'is-cargando');
        if (tipo) el.classList.add(tipo);
    }

    async function obtenerDesdeApi(metodoFn, rutaFallback) {
        if (typeof metodoFn === 'function') {
            return metodoFn();
        }
        if (typeof API.request === 'function') {
            return API.request(rutaFallback, { method: 'GET' });
        }
        const res = await fetch(`${API.BASE_URL}${rutaFallback}`);
        const data = await res.json().catch(() => ({}));
        if (!res.ok) {
            throw new Error(data.mensaje || `Error ${res.status} al consultar ${rutaFallback}`);
        }
        return data;
    }

    // --- Carga inicial de categorias y laptops ---

    async function cargarDatos() {
        const grid = $(SELECTORES.grid);
        if (!grid) return;

        mostrarEstado('Cargando catálogo de laptops…', 'is-cargando');

        try {
            const [respLaptops, respCategorias] = await Promise.all([
                obtenerDesdeApi(API.laptops && API.laptops.listar, '/api/laptops'),
                obtenerDesdeApi(API.categorias && API.categorias.listar, '/api/categorias')
                    .catch(() => [])
            ]);

            const categorias = extraerLista(respCategorias).filter((c) => c.activa !== false);
            estado.categorias.clear();
            categorias.forEach((c) => estado.categorias.set(Number(c.id), c.nombre));

            poblarSelectCategorias(categorias);

            // Solo equipos marcados como disponibles
            estado.laptops = extraerLista(respLaptops).filter((lap) => lap.disponible !== false);

            aplicarParametrosUrl();
            aplicarFiltrosYRenderizar();
            mostrarEstado('', null);
        } catch (error) {
            mostrarEstado(error.message || 'No se pudo cargar el catálogo.', 'is-error');
            grid.innerHTML = '';
        }
    }

    function poblarSelectCategorias(categorias) {
        const select = $(SELECTORES.categoria);
        if (!select || categorias.length === 0) return;

        const valorPrevio = select.value;
        const primeraOpcion = select.querySelector('option[value=""]');
        select.innerHTML = '';

        const optTodas = document.createElement('option');
        optTodas.value = '';
        optTodas.textContent = primeraOpcion ? primeraOpcion.textContent : 'Todas las categorías';
        select.appendChild(optTodas);

        categorias.forEach((cat) => {
            const opt = document.createElement('option');
            opt.value = String(cat.id);
            opt.textContent = cat.nombre;
            select.appendChild(opt);
        });

        if (valorPrevio) select.value = valorPrevio;
    }

    function aplicarParametrosUrl() {
        const params = new URLSearchParams(global.location.search);
        const q = params.get('q');
        const cat = params.get('categoria');

        const inputBusqueda = $(SELECTORES.busqueda);
        const selectCat = $(SELECTORES.categoria);
        if (q && inputBusqueda) inputBusqueda.value = q;
        if (cat && selectCat) selectCat.value = cat;
    }

    // --- Filtrado y ordenamiento ---

    function obtenerLaptopsFiltradas() {
        const texto = ($(SELECTORES.busqueda)?.value || '').trim().toLowerCase();
        const categoriaId = $(SELECTORES.categoria)?.value || '';
        const condicion = ($(SELECTORES.condicion)?.value || '').trim().toLowerCase();
        const precioMax = Number($(SELECTORES.precioMax)?.value || 0);
        const orden = $(SELECTORES.orden)?.value || '';

        let filtradas = estado.laptops.filter((lap) => {
            if (texto) {
                const bolsa = [
                    lap.marca,
                    lap.modelo,
                    lap.procesador,
                    lap.descripcion,
                    estado.categorias.get(Number(lap.categoriaId)) || ''
                ].join(' ').toLowerCase();
                if (!bolsa.includes(texto)) return false;
            }

            if (categoriaId && Number(lap.categoriaId) !== Number(categoriaId)) {
                return false;
            }

            if (condicion && String(lap.condicion || '').toLowerCase() !== condicion) {
                return false;
            }

            if (precioMax > 0 && Number(lap.precio) > precioMax) {
                return false;
            }

            return true;
        });

        switch (orden) {
            case 'precio-asc':
                filtradas.sort((a, b) => Number(a.precio) - Number(b.precio));
                break;
            case 'precio-desc':
                filtradas.sort((a, b) => Number(b.precio) - Number(a.precio));
                break;
            case 'ram-desc':
                filtradas.sort((a, b) => Number(b.ramGb) - Number(a.ramGb));
                break;
            case 'recientes':
                filtradas.sort((a, b) => new Date(b.fechaIngreso || 0) - new Date(a.fechaIngreso || 0));
                break;
            default:
                break;
        }

        return filtradas;
    }

    // --- Renderizado de tarjetas ---

    function crearTarjetaHtml(lap) {
        const titulo = `${lap.marca || ''} ${lap.modelo || ''}`.trim();
        const nombreCategoria = estado.categorias.get(Number(lap.categoriaId)) || '';
        const sinStock = Number(lap.stock || 0) <= 0;
        const etiquetaStock = sinStock
            ? 'Agotado'
            : (lap.stock <= 3 ? `Últimas ${lap.stock} piezas` : `Disponible (${lap.stock})`);

        return `
            <article class="tarjeta-laptop${sinStock ? ' is-agotado' : ''}" data-laptop-id="${lap.id}">
                <div class="tarjeta-laptop__media">
                    <img src="${escaparHtml(resolverImagen(lap.imagenUrl))}"
                         alt="${escaparHtml(titulo)}"
                         loading="lazy">
                    <div class="tarjeta-laptop__badges">
                        ${nombreCategoria ? `<span class="badge badge--categoria">${escaparHtml(nombreCategoria)}</span>` : ''}
                        ${lap.condicion ? `<span class="badge badge--condicion">${escaparHtml(lap.condicion)}</span>` : ''}
                        ${lap.incluyeMochila ? '<span class="badge badge--regalo">Incluye mochila</span>' : ''}
                    </div>
                </div>
                <div class="tarjeta-laptop__cuerpo">
                    <h3 class="tarjeta-laptop__titulo">${escaparHtml(titulo)}</h3>
                    <ul class="tarjeta-laptop__specs">
                        <li><strong>CPU:</strong> ${escaparHtml(lap.procesador)}</li>
                        <li><strong>RAM:</strong> ${Number(lap.ramGb)} GB</li>
                        <li><strong>Almacenamiento:</strong> ${Number(lap.almacenamientoGb)} GB</li>
                        <li><strong>Pantalla:</strong> ${Number(lap.pantallaPulgadas)}"</li>
                    </ul>
                    ${lap.descripcion ? `<p class="tarjeta-laptop__desc">${escaparHtml(lap.descripcion)}</p>` : ''}
                </div>
                <div class="tarjeta-laptop__pie">
                    <div>
                        <p class="tarjeta-laptop__precio">${formatoMoneda.format(Number(lap.precio || 0))}</p>
                        <small class="tarjeta-laptop__stock">${escaparHtml(etiquetaStock)}</small>
                    </div>
                    <button type="button"
                            class="btn btn--primario"
                            data-accion="agregar-carrito"
                            ${sinStock ? 'disabled' : ''}>
                        ${sinStock ? 'Agotado' : 'Agregar al carrito'}
                    </button>
                </div>
            </article>`;
    }

    function aplicarFiltrosYRenderizar() {
        const grid = $(SELECTORES.grid);
        if (!grid) return;

        const filtradas = obtenerLaptopsFiltradas();
        const elContador = $(SELECTORES.contadorResultados);
        if (elContador) {
            elContador.textContent = `${filtradas.length} equipo${filtradas.length === 1 ? '' : 's'} encontrado${filtradas.length === 1 ? '' : 's'}`;
        }

        if (filtradas.length === 0) {
            grid.innerHTML = '<p class="estado-vacio">No encontramos laptops con esos criterios de búsqueda.</p>';
            return;
        }

        grid.innerHTML = filtradas.map(crearTarjetaHtml).join('');
    }

    function vincularEventos() {
        const grid = $(SELECTORES.grid);
        if (grid) {
            grid.addEventListener('click', (event) => {
                const btn = event.target.closest('button[data-accion="agregar-carrito"]');
                if (!btn) return;

                const tarjeta = btn.closest('[data-laptop-id]');
                if (!tarjeta) return;

                const id = Number(tarjeta.dataset.laptopId);
                const laptop = estado.laptops.find((l) => Number(l.id) === id);
                if (!laptop) return;

                if (!global.VentaLapCarrito) {
                    console.error('VentaLapCarrito no está cargado.');
                    return;
                }

                const res = global.VentaLapCarrito.agregar(laptop, 1);
                if (res.ok) {
                    const textoOriginal = btn.textContent;
                    btn.textContent = 'Agregado ✓';
                    btn.classList.add('is-exito');
                    global.setTimeout(() => {
                        btn.textContent = textoOriginal;
                        btn.classList.remove('is-exito');
                    }, 1200);
                } else {
                    mostrarEstado(res.mensaje, 'is-error');
                }
            });
        }

        const disparar = () => aplicarFiltrosYRenderizar();
        const inputBusqueda = $(SELECTORES.busqueda);
        if (inputBusqueda) inputBusqueda.addEventListener('input', disparar);

        [SELECTORES.categoria, SELECTORES.condicion, SELECTORES.precioMax, SELECTORES.orden]
            .forEach((sel) => {
                const el = $(sel);
                if (el) el.addEventListener('change', disparar);
            });

        const btnLimpiar = $(SELECTORES.btnLimpiar);
        if (btnLimpiar) {
            btnLimpiar.addEventListener('click', () => {
                [SELECTORES.busqueda, SELECTORES.categoria, SELECTORES.condicion, SELECTORES.precioMax, SELECTORES.orden]
                    .forEach((sel) => {
                        const el = $(sel);
                        if (el) el.value = '';
                    });
                aplicarFiltrosYRenderizar();
            });
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        vincularEventos();
        cargarDatos();
    });
})(window);
