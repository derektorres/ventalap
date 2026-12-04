<%-- 
    Document   : login
    Created on : 3 dic. 2026, 00:51:11
    Author     : torre
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="es-MX">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta name="description" content="Accede a tu cuenta de VentaLap para comprar y consultar tus pedidos.">
        <meta name="author" content="Equipo VentaLap">
        <meta name="theme-color" content="#0f172a">
        <title>VentaLap | Iniciar sesión</title>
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
                    <li><a href="${pageContext.request.contextPath}/mis-compras.jsp">Mis compras</a></li>
                    <li><a href="${pageContext.request.contextPath}/login.jsp" aria-current="page">Iniciar sesión</a></li>
                    <li><a class="btn btn--secundario btn--chico" href="${pageContext.request.contextPath}/registro.jsp">Crear cuenta</a></li>
                </ul>
            </nav>
        </header>
        <main id="contenido" class="l-centrado">
            <h1>Iniciar sesión</h1>
            <form id="form-login" class="formulario" action="${pageContext.request.contextPath}/admin/login" method="post" novalidate>
                <fieldset>
                    <legend class="visually-hidden">Datos de acceso</legend>
                    <label for="login-correo">Correo electrónico <abbr title="obligatorio">*</abbr>
                        <input type="email" id="login-correo" name="correo" value="${correo}" required autocomplete="email" placeholder="nombre@correo.com">
                    </label>
                    <label for="login-password">Contraseña <abbr title="obligatorio">*</abbr>
                        <input type="password" id="login-password" name="password" required minlength="8" autocomplete="current-password">
                    </label>
                    <label><input type="checkbox" name="recordar" value="true"> Mantener mi sesión iniciada</label>
                    <button type="submit" class="btn">Entrar</button>
                    <p id="login-mensaje" role="alert">${not empty error ? error : (param.logout eq '1' ? 'Has cerrado sesión correctamente.' : '')}</p>
                </fieldset>
            </form>
            <p>¿Todavía no tienes cuenta? <a href="registro.jsp">Crea una gratis</a>.</p>
        </main>
        <footer>
            <p>&copy; 2026 VentaLap. Laptops nuevas y reacondicionadas.</p>
            <p><a href="mailto:contacto@ventalap.example">contacto@ventalap.example</a></p>
        </footer>
        <script src="${pageContext.request.contextPath}/assets/js/api.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/auth.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/api.js" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/auth.js" defer></script>
    </body>
</html>
