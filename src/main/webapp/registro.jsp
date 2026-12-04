<%-- 
    Document   : registro
    Created on : 3 dic. 2026, 00:50:18
    Author     : torre
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="es-MX">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta name="description" content="Regístrate en VentaLap para comprar laptops y dar seguimiento a tus pedidos.">
        <meta name="author" content="Equipo VentaLap">
        <meta name="theme-color" content="#0f172a">
        <title>VentaLap | Crear cuenta</title>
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
                    <li><a href="${pageContext.request.contextPath}/login.jsp">Iniciar sesión</a></li>
                    <li><a class="btn btn--secundario btn--chico" href="${pageContext.request.contextPath}/registro.jsp" aria-current="page">Crear cuenta</a></li>
                </ul>
            </nav>
        </header>
        <main id="contenido" class="l-centrado">
            <h1>Crear cuenta</h1>
            <p>Los campos marcados con <abbr title="obligatorio">*</abbr> son obligatorios.</p>
            <form id="form-registro" class="formulario" novalidate method="post">
                <fieldset>
                    <legend>Tus datos</legend>
                    <label for="reg-nombre">Nombre completo <abbr title="obligatorio">*</abbr>
                        <input type="text" id="reg-nombre" name="nombreCompleto" required minlength="3" maxlength="100" autocomplete="name">
                    </label>
                    <label for="reg-correo">Correo electrónico <abbr title="obligatorio">*</abbr>
                        <input type="email" id="reg-correo" name="correo" required autocomplete="email" placeholder="nombre@correo.com">
                    </label>
                    <label for="reg-telefono">Teléfono a 10 dígitos
                        <input type="tel" id="reg-telefono" name="telefono" pattern="[0-9]{10}" inputmode="numeric" autocomplete="tel" placeholder="5512345678">
                    </label>
                    <label for="reg-nacimiento">Fecha de nacimiento <abbr title="obligatorio">*</abbr>
                        <input type="date" id="reg-nacimiento" name="fechaNacimiento" required min="1920-01-01" max="2008-12-31">
                    </label>
                    <label for="reg-password">Contraseña <abbr title="obligatorio">*</abbr>
                        <input type="password" id="reg-password" name="password" required minlength="8" pattern="(?=.*\d)(?=.*[A-Za-z]).{8,}" autocomplete="new-password" aria-describedby="ayuda-password">
                        <small id="ayuda-password">Mínimo 8 caracteres, con letras y números.</small>
                    </label>
                    <label for="reg-confirmar">Confirmar contraseña <abbr title="obligatorio">*</abbr>
                        <input type="password" id="reg-confirmar" name="confirmar" required minlength="8" autocomplete="new-password">
                    </label>
                    <label><input type="checkbox" name="terminos" required> Acepto los términos y el aviso de privacidad <abbr title="obligatorio">*</abbr></label>
                    <button type="submit" class="btn">Registrarme</button>
                    <p id="registro-mensaje" role="alert"></p>
                </fieldset>
            </form>
            <p>¿Ya tienes cuenta? <a href="login.jsp">Inicia sesión</a>.</p>
        </main>
        <footer>
            <p>&copy; 2026 VentaLap. Laptops nuevas y reacondicionadas.</p>
            <p><a href="mailto:contacto@ventalap.example">contacto@ventalap.example</a></p>
        </footer>
        <script src="${pageContext.request.contextPath}/assets/js/api.js?v=20261204" defer></script>
        <script src="${pageContext.request.contextPath}/assets/js/auth.js?v=20261204" defer></script>
    </body>
</html>
