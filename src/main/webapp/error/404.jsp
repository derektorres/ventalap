<%@page contentType="text/html" pageEncoding="UTF-8" isErrorPage="true"%>
<!DOCTYPE html>
<html lang="es-MX">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta name="description" content="Página no encontrada">
        <meta name="author" content="Equipo VentaLap">
        <meta name="theme-color" content="#0f172a">
        <title>VentaLap | Error 404</title>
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
        </header>
        <main id="contenido" class="l-centrado">
            <section class="mensaje-error" aria-labelledby="titulo-error">
                <p aria-hidden="true">404</p>
                <h1 id="titulo-error">Página no encontrada</h1>
                <p>No encontramos la página que buscas. Puede que el enlace esté roto o que la página ya no exista.</p>
                <a class="btn" href="${pageContext.request.contextPath}/index.jsp">Volver al catálogo</a>
            </section>
        </main>
        <footer>
            <p>&copy; 2026 VentaLap. Laptops nuevas y reacondicionadas.</p>
            <p><a href="mailto:contacto@ventalap.example">contacto@ventalap.example</a></p>
        </footer>
    </body>
</html>
