<%-- 
    Document   : index
    Created on : 30 nov 2026, 6:24:43 p.m.
    Author     : jycas
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="es-MX">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta name="description" content="Compra laptops nuevas y reacondicionadas. Filtra por marca, categoría y precio.">
        <meta name="author" content="Equipo VentaLap">
        <meta name="theme-color" content="#0f172a">
        <title>VentaLap | Catálogo de laptops</title>
        <link rel="icon" href="${pageContext.request.contextPath}/assets/img/logolaptop.png" type="image/png">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/theme.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/base.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/layout.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/module.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/state.css">
    </head>
    <body>
        <a class="skip-link" href="#contenido">Saltar al contenido principal</a>
        <header>
            <a class="marca" href="${pageContext.request.contextPath}/index.jsp">
                <img src="${pageContext.request.contextPath}/assets/img/logolaptop.png" alt="" width="40" height="40">
                <span>VentaLap</span>
            </a>
            <nav aria-label="Principal">
                <ul class="menu">
                    <li><a href="${pageContext.request.contextPath}/index.jsp" aria-current="page">Catálogo</a></li>
                    <li><a href="${pageContext.request.contextPath}/mis-compras.jsp">Mis compras</a></li>
                    <li><a href="${pageContext.request.contextPath}/login.jsp">Iniciar sesión</a></li>
                    <li><a class="btn btn--secundario btn--chico" href="${pageContext.request.contextPath}/registro.jsp">Crear cuenta</a></li>
                </ul>
            </nav>
        </header>
        <main id="contenido" class="l-catalogo">
            <section class="l-portada portada" aria-labelledby="titulo-portada">
                <h1 id="titulo-portada">Laptops nuevas y reacondicionadas</h1>
                <p>Encuentra la computadora que necesitas para estudiar, trabajar o jugar, con garantía y envío a todo el país.</p>
            </section>

            <form id="form-filtros" class="l-filtros filtros" role="search" aria-label="Filtrar laptops">
                <fieldset>
                    <legend>Filtrar catálogo</legend>
                    <label for="filtro-busqueda">Buscar por marca o modelo
                        <input type="search" id="filtro-busqueda" name="q" placeholder="Ej. Lenovo ThinkPad" autocomplete="off">
                    </label>
                    <label for="filtro-categoria">Categoría
                        <select id="filtro-categoria" name="categoria">
                            <option value="">Todas las categorías</option>
                        </select>
                    </label>
                    <label for="filtro-precio">Precio máximo (MXN)
                        <input type="number" id="filtro-precio" name="precioMax" min="0" step="500" inputmode="numeric" placeholder="Sin límite">
                    </label>
                    <fieldset class="opciones">
                        <legend>Condición</legend>
                        <label><input type="radio" name="condicion" value="" checked> Todas</label>
                        <label><input type="radio" name="condicion" value="Nueva"> Nueva</label>
                        <label><input type="radio" name="condicion" value="Reacondicionada"> Reacondicionada</label>
                    </fieldset>
                    <label><input type="checkbox" name="soloDisponibles" value="true"> Solo con existencias</label>
                    <label><input type="checkbox" name="conMochila" value="true"> Incluye mochila</label>
                    <button type="reset" class="btn btn--secundario">Limpiar filtros</button>
                </fieldset>
            </form>

            <section class="l-lista" aria-labelledby="titulo-catalogo">
                <h2 id="titulo-catalogo">Catálogo</h2>
                <p id="catalogo-estado" class="aviso is-cargando" role="status">Cargando catálogo…</p>
                <ul id="catalogo-lista" class="l-tarjetas lista-limpia"></ul>
            </section>

            <aside class="l-carrito carrito" aria-labelledby="titulo-carrito">
                <h2 id="titulo-carrito">Tu carrito</h2>
                <p id="carrito-vacio">Aún no agregas laptops.</p>
                <ul id="carrito-lista" class="lista-limpia" aria-live="polite"></ul>
                <p class="carrito__total"><span>Total</span> <output id="carrito-total" for="carrito-lista">$0.00</output></p>
                <form id="form-compra" class="formulario">
                    <fieldset>
                        <legend class="visually-hidden">Datos de compra</legend>
                        <label for="compra-direccion">Dirección de envío <abbr title="obligatorio">*</abbr>
                            <textarea id="compra-direccion" name="direccionEnvio" rows="3" required minlength="10"></textarea>
                        </label>
                        <label for="compra-pago">Método de pago <abbr title="obligatorio">*</abbr>
                            <select id="compra-pago" name="metodoPago" required>
                                <option value="">Selecciona una opción</option>
                                <option value="Tarjeta">Tarjeta</option>
                                <option value="Transferencia">Transferencia</option>
                                <option value="PayPal">PayPal</option>
                                <option value="Efectivo">Efectivo en entrega</option>
                            </select>
                        </label>
                        <button type="submit" id="btn-comprar" class="btn" disabled>Finalizar compra</button>
                        <p id="compra-mensaje" role="status"></p>
                    </fieldset>
                </form>
            </aside>

            <template id="tpl-laptop">
                <li>
                    <article class="tarjeta">
                        <img class="tarjeta__imagen" src="" alt="" width="320" height="240" loading="lazy">
                        <h3 class="tarjeta__titulo"></h3>
                        <p class="tarjeta__specs"></p>
                        <p class="tarjeta__precio"></p>
                        <button type="button" class="btn" data-accion="agregar">Agregar al carrito</button>
                    </article>
                </li>
            </template>
        </main>
        <footer>
            <p>&copy; 2026 VentaLap. Laptops nuevas y reacondicionadas.</p>
            <p><a href="mailto:contacto@ventalap.example">contacto@ventalap.example</a></p>
        </footer>
        <script src="${pageContext.request.contextPath}/assets/js/api.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/auth.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/catalogo.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/carrito.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/api.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/auth.js" defer></script>

    </body>
</html>
