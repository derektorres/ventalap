<%-- 
    Document   : mis-compras
    Created on : 3 dic. 2026, 00:50:44
    Author     : torre
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="es-MX">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta name="description" content="Consulta el historial y el estado de tus pedidos en VentaLap.">
        <meta name="author" content="Equipo VentaLap">
        <meta name="theme-color" content="#0f172a">
        <title>VentaLap | Mis compras</title>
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
                    <li><a href="${pageContext.request.contextPath}/index.jsp">Catálogo</a></li>
                    <li><a href="${pageContext.request.contextPath}/mis-compras.jsp" aria-current="page">Mis compras</a></li>
                    <li><a href="${pageContext.request.contextPath}/login.jsp">Iniciar sesión</a></li>
                    <li><a class="btn btn--secundario btn--chico" href="${pageContext.request.contextPath}/registro.jsp">Crear cuenta</a></li>
                </ul>
            </nav>
        </header>
        <main id="contenido" class="l-admin">
            <h1>Mis compras</h1>
            <form id="form-historial" class="formulario formulario--linea" role="search" aria-label="Filtrar mis pedidos">
                <label for="historial-estado">Estado del pedido
                    <select id="historial-estado" name="estado">
                        <option value="">Todos</option>
                        <option value="Pendiente">Pendiente</option>
                        <option value="Pagado">Pagado</option>
                        <option value="Enviado">Enviado</option>
                        <option value="Entregado">Entregado</option>
                        <option value="Cancelado">Cancelado</option>
                    </select>
                </label>
            </form>
            <p id="historial-estado-carga" class="aviso is-cargando" role="status">Cargando tus pedidos…</p>
            <section class="tabla-scroll" tabindex="0" aria-label="Tabla de pedidos">
                <table class="tabla">
                    <caption>Historial de pedidos</caption>
                    <thead>
                        <tr>
                            <th scope="col">Pedido</th>
                            <th scope="col">Fecha</th>
                            <th scope="col">Dirección de envío</th>
                            <th scope="col">Total</th>
                            <th scope="col">Estado</th>
                            <th scope="col">Comprobante / Acción</th>
                        </tr>
                    </thead>
                    <tbody id="historial-cuerpo">
                        <tr>
                            <td colspan="6">Aún no hay pedidos para mostrar.</td>
                        </tr>
                    </tbody>
                </table>
            </section>
        </main>
        <footer>
            <p>&copy; 2026 VentaLap. Laptops nuevas y reacondicionadas.</p>
            <p><a href="mailto:contacto@ventalap.example">contacto@ventalap.example</a></p>
        </footer>
        <script src="${pageContext.request.contextPath}/assets/js/api.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/auth.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/historial.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/api.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/auth.js" defer></script>
    </body>
</html>
