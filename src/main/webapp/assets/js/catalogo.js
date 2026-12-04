(function (global) {
    'use strict';

    const API = global.VentaLapAPI;
    if (!API) return;

    const formatoMoneda = new Intl.NumberFormat('es-MX', {
        style: 'currency',
        currency: 'MXN'
    });

    const estado = {
        laptops: [],
        categorias: new Map()
    };

    function resolverImagen(url) {
        if (!url) return `${API.BASE_URL}/assets/img/logolaptop.png`;
        if (/^https?:\/\//i.test(url) || url.startsWith('/')) return url;
        return `${API.BASE_URL}/${url}`;
    }

    function mostrarEstado(texto, tipo) {
        const el = document.getElementById('catalogo-estado');
        if (!el) return;
        el.textContent = texto || '';
        el.hidden = !texto;
        el.classList.remove('is-error', 'is-exito', 'is-cargando');
        if (tipo) el.classList.add(tipo);
    }

    async function cargarDatos() {
        const lista = document.getElementById('catalogo-lista');
        if (!lista) return;

        mostrarEstado('Cargando catálogo…', 'is-cargando');

        try {
            const [respLaptops, respCategorias] = await Promise.all([
                API.laptops.listar(),
                API.categorias.listar().catch(() => ({ data: [] }))
            ]);

            const categorias = Array.isArray(respCategorias?.data) ? respCategorias.data : [];
            estado.categorias.clear();
            categorias.forEach((c) => estado.categorias.set(Number(c.id), c.nombre));
            poblarSelectCategorias(categorias);

            estado.laptops = Array.isArray(respLaptops?.data) ? respLaptops.data : [];
            aplicarFiltrosYRenderizar();
            mostrarEstado('', null);
        } catch (error) {
            mostrarEstado(error.message || 'No se pudo cargar el catálogo.', 'is-error');
            lista.innerHTML = '';
        }
    }

    function poblarSelectCategorias(categorias) {
        const select = document.getElementById('filtro-categoria');
        if (!select) return;

        select.innerHTML = '<option value="">Todas las categorías</option>';
        categorias.forEach((cat) => {
            const opt = document.createElement('option');
            opt.value = String(cat.id);
            opt.textContent = cat.nombre;
            select.appendChild(opt);
        });
    }

    function obtenerLaptopsFiltradas() {
        const form = document.getElementById('form-filtros');
        if (!form) return estado.laptops;

        const q = (document.getElementById('filtro-busqueda')?.value || '').trim().toLowerCase();
        const categoriaId = document.getElementById('filtro-categoria')?.value || '';
        const precioMax = Number(document.getElementById('filtro-precio')?.value || 0);
        const condicion = (form.querySelector('input[name="condicion"]:checked')?.value || '').toLowerCase();
        const soloDisponibles = Boolean(form.querySelector('input[name="soloDisponibles"]')?.checked);
        const conMochila = Boolean(form.querySelector('input[name="conMochila"]')?.checked);

        return estado.laptops.filter((lap) => {
            if (q) {
                const texto = [
                    lap.marca,
                    lap.modelo,
                    lap.procesador,
                    lap.descripcion,
                    estado.categorias.get(Number(lap.categoriaId)) || ''
                ].join(' ').toLowerCase();
                if (!texto.includes(q)) return false;
            }
            if (categoriaId && Number(lap.categoriaId) !== Number(categoriaId)) return false;
            if (precioMax > 0 && Number(lap.precio) > precioMax) return false;
            if (condicion && String(lap.condicion || '').toLowerCase() !== condicion) return false;
            if (soloDisponibles && (!lap.disponible || Number(lap.stock) <= 0)) return false;
            if (conMochila && !lap.incluyeMochila) return false;
            return true;
        });
    }

    function aplicarFiltrosYRenderizar() {
        const lista = document.getElementById('catalogo-lista');
        const tpl = document.getElementById('tpl-laptop');
        if (!lista || !tpl) return;

        const filtradas = obtenerLaptopsFiltradas();
        lista.innerHTML = '';

        if (filtradas.length === 0) {
            mostrarEstado('No se encontraron laptops con esos filtros.', null);
            return;
        }
        mostrarEstado('', null);

        const fragmento = document.createDocumentFragment();

        filtradas.forEach((lap) => {
            const clon = tpl.content.cloneNode(true);
            const li = clon.querySelector('li');
            const img = clon.querySelector('.tarjeta__imagen');
            const titulo = clon.querySelector('.tarjeta__titulo');
            const specs = clon.querySelector('.tarjeta__specs');
            const precio = clon.querySelector('.tarjeta__precio');
            const btn = clon.querySelector('button[data-accion="agregar"]');

            const nombreCompleto = `${lap.marca || ''} ${lap.modelo || ''}`.trim();
            const sinStock = !lap.disponible || Number(lap.stock) <= 0;

            if (li) li.dataset.laptopId = String(lap.id);
            if (img) {
                img.src = resolverImagen(lap.imagenUrl);
                img.alt = nombreCompleto;
            }
            if (titulo) titulo.textContent = nombreCompleto;
            if (specs) {
                const detalles = [
                    lap.procesador,
                    lap.ramGb ? `${lap.ramGb} GB RAM` : '',
                    lap.almacenamientoGb ? `${lap.almacenamientoGb} GB` : '',
                    lap.pantallaPulgadas ? `${lap.pantallaPulgadas}"` : '',
                    lap.condicion,
                    lap.incluyeMochila ? 'Incluye mochila' : '',
                    sinStock ? 'Agotada' : `Stock: ${lap.stock}`
                ].filter(Boolean);
                specs.textContent = detalles.join(' · ');
            }
            if (precio) {
                precio.textContent = formatoMoneda.format(Number(lap.precio || 0));
            }
            if (btn) {
                btn.disabled = sinStock;
                btn.textContent = sinStock ? 'Agotada' : 'Agregar al carrito';
            }

            fragmento.appendChild(clon);
        });

        lista.appendChild(fragmento);
    }

    function vincularEventos() {
        const lista = document.getElementById('catalogo-lista');
        if (lista) {
            lista.addEventListener('click', (event) => {
                const btn = event.target.closest('button[data-accion="agregar"]');
                if (!btn) return;

                const li = btn.closest('li[data-laptop-id]');
                if (!li) return;

                const laptop = estado.laptops.find((l) => Number(l.id) === Number(li.dataset.laptopId));
                if (!laptop || !global.VentaLapCarrito) return;

                const res = global.VentaLapCarrito.agregar(laptop, 1);
                if (res.ok) {
                    const original = btn.textContent;
                    btn.textContent = 'Agregada ✓';
                    global.setTimeout(() => { btn.textContent = original; }, 1000);
                } else {
                    mostrarEstado(res.mensaje, 'is-error');
                }
            });
        }

        const form = document.getElementById('form-filtros');
        if (form) {
            form.addEventListener('input', aplicarFiltrosYRenderizar);
            form.addEventListener('change', aplicarFiltrosYRenderizar);
            form.addEventListener('reset', () => {
                global.setTimeout(aplicarFiltrosYRenderizar, 0);
            });
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        vincularEventos();
        cargarDatos();
    });
})(window);